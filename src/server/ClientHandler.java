package server;

import java.net.*;
import java.io.*;
import protocol.*;
import utils.JSONUtils;

// thread pra cada cliente conectado
public class ClientHandler implements Runnable {
    
    private Socket clientSocket;
    private ChatServer server;
    private BufferedReader input;
    private PrintWriter output;
    private String username;
    private String currentRoom;
    private boolean connected = true;
    private long lastHeartbeat;
    
    public ClientHandler(Socket socket, ChatServer server) {
        this.clientSocket = socket;
        this.server = server;
        this.lastHeartbeat = System.currentTimeMillis();
        
        System.out.println("DEBUG: Criando ClientHandler para " + socket.getInetAddress());
        
        try {
            input = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            output = new PrintWriter(socket.getOutputStream(), true);
            System.out.println("DEBUG: Streams criados com sucesso");
        } catch(IOException e) {
            System.out.println("Erro criando streams: " + e.getMessage());
        }
    }
    
    @Override
    public void run() {
        System.out.println("DEBUG: ClientHandler iniciado para " + clientSocket.getInetAddress());
        try {
            String inputLine;
            while(connected && (inputLine = input.readLine()) != null) {
                
                System.out.println(">>> MENSAGEM RECEBIDA <<<");
                System.out.println("PROTOCOLO: TCP/JSON");
                System.out.println("ORIGEM: " + clientSocket.getInetAddress() + ":" + clientSocket.getPort());
                System.out.println("CONTEUDO: " + inputLine);
                
                // processar mensagem JSON
                Message msg = JSONUtils.jsonToMessage(inputLine);
                if(msg != null) {
                    System.out.println("PARSE: Sucesso - Tipo: " + msg.getType() + ", Usuario: " + msg.getSender());
                    processMessage(msg);
                    lastHeartbeat = System.currentTimeMillis();
                } else {
                    System.out.println("PARSE: ERRO - JSON invalido");
                    System.out.println("Mensagem invalida recebida: " + inputLine);
                }
                System.out.println(""); // linha em branco
            }
            
        } catch(IOException e) {
            System.out.println("DEBUG: IOException no ClientHandler: " + e.getMessage());
            System.out.println("Erro na comunicacao com cliente: " + e.getMessage());
        } finally {
            System.out.println("DEBUG: ClientHandler finalizando para " + (username != null ? username : "cliente desconhecido"));
            disconnect();
        }
    }
    
    // processar diferentes tipos de mensagem
    private void processMessage(Message msg) {
        System.out.println("=== PROCESSAMENTO DE MENSAGEM ===");
        System.out.println("TIPO: " + msg.getType());
        System.out.println("USUARIO: " + msg.getSender());
        System.out.print("ACAO: ");
        
        switch(msg.getType()) {
            case CONNECT:
                System.out.println("Autenticar usuario no servidor");
                handleConnect(msg);
                break;
            case JOIN_ROOM:
                System.out.println("Entrar em sala de chat");
                handleJoinRoom(msg);
                break;
            case LEAVE_ROOM:
                System.out.println("Sair da sala atual");
                handleLeaveRoom(msg);
                break;
            case ROOM_MESSAGE:
                System.out.println("Broadcast mensagem para sala");
                handleRoomMessage(msg);
                break;
            case PRIVATE_MESSAGE:
                System.out.println("Enviar mensagem privada");
                handlePrivateMessage(msg);
                break;
            case LIST_USERS:
                System.out.println("Listar usuarios online");
                handleListUsers(msg);
                break;
            case LIST_FILES:
                System.out.println("Listar arquivos disponiveis");
                handleListFiles(msg);
                break;
            case REGISTER_FILE:
                System.out.println("Registrar arquivo para P2P");
                handleRegisterFile(msg);
                break;
            case REQUEST_FILE:
                System.out.println("Solicitar info para download P2P");
                handleRequestFile(msg);
                break;
            case HEARTBEAT:
                System.out.println("Verificar conexao ativa");
                handleHeartbeat(msg);
                break;
            case DISCONNECT:
                System.out.println("Desconectar do servidor");
                handleDisconnect(msg);
                break;
            default:
                System.out.println("ERRO - Tipo nao suportado");
                sendError("Tipo de mensagem nao suportado: " + msg.getType());
        }
        System.out.println(""); // linha em branco
    }
    
    private void handleConnect(Message msg) {
        System.out.println("DEBUG: Processando CONNECT");
        username = msg.getSender();
        System.out.println("DEBUG: Username extraido: " + username);
        
        if(username != null && !username.isEmpty()) {
            System.out.println("DEBUG: Adicionando cliente '" + username + "' ao mapa de clientes conectados");
            ChatServer.connectedClients.put(username, this);
            System.out.println("DEBUG: Total de clientes conectados: " + ChatServer.connectedClients.size());
            
            sendAck("Conectado com sucesso");
            System.out.println("Cliente conectado: " + username);
        } else {
            System.out.println("DEBUG: Username invalido ou vazio");
            sendError("Username invalido");
        }
    }
    
    private void handleJoinRoom(Message msg) {
        System.out.println("DEBUG: Processando JOIN_ROOM para usuario: " + username);
        
        if(username == null) {
            System.out.println("DEBUG: Usuario nao conectado tentando entrar em sala");
            sendError("Voce precisa se conectar primeiro");
            return;
        }
        
        String roomName = (String) msg.getPayloadValue("room");
        System.out.println("DEBUG: Nome da sala extraido do payload: " + roomName);
        
        if(roomName == null) {
            roomName = "general"; // default
            System.out.println("DEBUG: Usando sala default 'general'");
        }
        
        // sair da sala atual
        if(currentRoom != null) {
            System.out.println("DEBUG: Usuario ja esta na sala '" + currentRoom + "', saindo primeiro");
            Room oldRoom = ChatServer.rooms.get(currentRoom);
            if(oldRoom != null) {
                oldRoom.removeUser(username);
                System.out.println("DEBUG: Usuario removido da sala anterior");
            }
        }
        
        // entrar na nova sala
        System.out.println("DEBUG: Entrando na sala '" + roomName + "'");
        Room room = ChatServer.rooms.computeIfAbsent(roomName, Room::new);
        room.addUser(username);
        currentRoom = roomName;
        
        System.out.println("DEBUG: Usuario '" + username + "' agora esta na sala '" + roomName + "'");
        System.out.println("DEBUG: Sala '" + roomName + "' tem " + room.getUsers().size() + " usuarios");
        
        sendAck("Entrou na sala: " + roomName);
        
        // notificar outros usuarios
        System.out.println("DEBUG: Notificando outros usuarios da entrada");
        Message notification = new Message(MessageType.SERVER_INFO, "SERVER");
        notification.setRoom(roomName);
        notification.addPayload("text", username + " entrou na sala");
        ChatServer.broadcastToRoom(roomName, notification);
    }
    
    private void handleLeaveRoom(Message msg) {
        if(currentRoom != null) {
            Room room = ChatServer.rooms.get(currentRoom);
            if(room != null) {
                room.removeUser(username);
                
                // notificar outros usuarios
                Message notification = new Message(MessageType.SERVER_INFO, "SERVER");
                notification.setRoom(currentRoom);
                notification.addPayload("text", username + " saiu da sala");
                ChatServer.broadcastToRoom(currentRoom, notification);
            }
            
            currentRoom = null;
            sendAck("Saiu da sala");
        } else {
            sendError("Voce nao esta em nenhuma sala");
        }
    }
    
    private void handleRoomMessage(Message msg) {
        if(currentRoom == null) {
            sendError("Voce nao esta em nenhuma sala");
            return;
        }
        
        String text = (String) msg.getPayloadValue("text");
        if(text != null && !text.trim().isEmpty()) {
            msg.setRoom(currentRoom);
            
            // adicionar no historico
            Room room = ChatServer.rooms.get(currentRoom);
            if(room != null) {
                room.addMessage("[" + username + "] " + text);
            }
            
            // broadcast pra sala
            ChatServer.broadcastToRoom(currentRoom, msg);
        }
    }
    
    private void handlePrivateMessage(Message msg) {
        String target = (String) msg.getPayloadValue("target");
        String text = (String) msg.getPayloadValue("text");
        
        if(target != null && text != null) {
            ChatServer.sendPrivateMessage(target, msg);
            sendAck("Mensagem privada enviada para " + target);
        } else {
            sendError("Parametros invalidos para mensagem privada");
        }
    }
    
    private void handleListUsers(Message msg) {
        if(currentRoom != null) {
            Room room = ChatServer.rooms.get(currentRoom);
            if(room != null) {
                Message response = new Message(MessageType.SERVER_INFO, "SERVER");
                response.addPayload("users", room.getUsers());
                response.addPayload("room", currentRoom);
                sendMessage(response);
            }
        }
    }
    
    private void handleListFiles(Message msg) {
        if(currentRoom != null) {
            var files = ChatServer.fileRegistry.getFilesInRoom(currentRoom);
            Message response = new Message(MessageType.SERVER_INFO, "SERVER");
            response.addPayload("files", files);
            response.addPayload("room", currentRoom);
            sendMessage(response);
        }
    }
    
    private void handleRegisterFile(Message msg) {
        if(currentRoom == null) {
            sendError("Entre em uma sala primeiro");
            return;
        }
        
        System.out.println("DEBUG: Processando REGISTER_FILE");
        System.out.println("DEBUG: Payload completo: " + msg.getPayload());
        
        String fileName = (String) msg.getPayloadValue("fileName");
        Object fileSizeObj = msg.getPayloadValue("fileSize");
        String md5Hash = (String) msg.getPayloadValue("md5Hash");
        Object p2pPortObj = msg.getPayloadValue("p2pPort");
        String ownerIP = (String) msg.getPayloadValue("ownerIP");
        
        System.out.println("DEBUG: fileName=" + fileName);
        System.out.println("DEBUG: fileSizeObj=" + fileSizeObj + " (tipo: " + (fileSizeObj != null ? fileSizeObj.getClass() : "null") + ")");
        System.out.println("DEBUG: md5Hash=" + md5Hash);
        System.out.println("DEBUG: p2pPortObj=" + p2pPortObj + " (tipo: " + (p2pPortObj != null ? p2pPortObj.getClass() : "null") + ")");
        System.out.println("DEBUG: ownerIP=" + ownerIP);
        
        // conversao mais robusta
        Long fileSize = null;
        if(fileSizeObj instanceof Number) {
            fileSize = ((Number) fileSizeObj).longValue();
        }
        
        Integer p2pPort = null;
        if(p2pPortObj instanceof Number) {
            p2pPort = ((Number) p2pPortObj).intValue();
        }
        
        if(fileName != null && fileSize != null && md5Hash != null && p2pPort != null) {
            FileMetadata file = new FileMetadata(fileName, fileSize, md5Hash);
            file.p2pPort = p2pPort;
            file.host_ip = ownerIP != null ? ownerIP : clientSocket.getInetAddress().getHostAddress();
            file.ownerUser = username;
            
            System.out.println("DEBUG: Registrando arquivo: " + file.toString());
            
            if(ChatServer.fileRegistry.registerFile(currentRoom, username, file)) {
                System.out.println("DEBUG: Arquivo registrado com sucesso!");
                sendAck("Arquivo registrado: " + fileName);
            } else {
                System.out.println("DEBUG: Erro ao registrar arquivo!");
                sendError("Erro registrando arquivo");
            }
        } else {
            System.out.println("DEBUG: Parametros invalidos - fileName=" + fileName + ", fileSize=" + fileSize + ", md5Hash=" + md5Hash + ", p2pPort=" + p2pPort);
            sendError("Parametros invalidos para registro de arquivo");
        }
    }
    
    private void handleRequestFile(Message msg) {
        String fileName = (String) msg.getPayloadValue("fileName");
        if(fileName != null && currentRoom != null) {
            FileMetadata file = ChatServer.fileRegistry.findFile(currentRoom, fileName);
            if(file != null) {
                Message response = new Message(MessageType.FILE_TRANSFER_INFO, "SERVER");
                response.addPayload("fileName", fileName);
                response.addPayload("host", file.host_ip);
                response.addPayload("port", file.p2pPort);
                response.addPayload("fileSize", file.fileSize);
                response.addPayload("md5Hash", file.md5Hash);
                sendMessage(response);
            } else {
                sendError("Arquivo nao encontrado: " + fileName);
            }
        }
    }
    
    private void handleHeartbeat(Message msg) {
        lastHeartbeat = System.currentTimeMillis();
        sendMessage(new Message(MessageType.HEARTBEAT, "SERVER"));
    }
    
    private void handleDisconnect(Message msg) {
        disconnect();
    }
    
    // enviar mensagem pro cliente
    public void sendMessage(Message msg) {
        if(output != null && connected) {
            String json = JSONUtils.messageToJSON(msg);
            if(json != null) {
                System.out.println("<<< MENSAGEM ENVIADA <<<");
                System.out.println("PROTOCOLO: TCP/JSON");
                System.out.println("DESTINO: " + (username != null ? username : "cliente") + " (" + clientSocket.getInetAddress() + ")");
                System.out.println("TIPO: " + msg.getType());
                System.out.println("CONTEUDO: " + json);
                System.out.println(""); // linha em branco
                output.println(json);
            } else {
                System.out.println("ERRO: Falha ao converter mensagem para JSON");
            }
        } else {
            System.out.println("ERRO: Nao foi possivel enviar - output: " + (output != null) + ", connected: " + connected);
        }
    }
    
    private void sendAck(String text) {
        System.out.println("DEBUG: Enviando ACK: " + text);
        Message ack = new Message(MessageType.ACK, "SERVER");
        ack.addPayload("text", text);
        sendMessage(ack);
    }
    
    private void sendError(String error) {
        System.out.println("DEBUG: Enviando ERROR: " + error);
        Message errorMsg = new Message(MessageType.ERROR, "SERVER");
        errorMsg.addPayload("error", error);
        sendMessage(errorMsg);
    }
    
    // desconectar cliente
    private void disconnect() {
        connected = false;
        
        if(username != null) {
            // remover das estruturas
            ChatServer.connectedClients.remove(username);
            
            if(currentRoom != null) {
                Room room = ChatServer.rooms.get(currentRoom);
                if(room != null) {
                    room.removeUser(username);
                }
            }
            
            // remover arquivos
            ChatServer.fileRegistry.removeUserFiles(username);
            
            System.out.println("Cliente desconectado: " + username);
        }
        
        try {
            if(clientSocket != null) clientSocket.close();
        } catch(IOException e) {
            // ignorar
        }
    }
    
    // getters
    public String getUsername() { return username; }
    public boolean isConnected() { return connected; }
    public long getLastHeartbeat() { return lastHeartbeat; }
}
