package client;

import protocol.*;
import utils.JSONUtils;
import java.net.*;
import java.io.*;
import java.util.Scanner;

// cliente principal do chat
public class ChatClient {
    
    private Socket socket;
    private PrintWriter output;
    private BufferedReader input;
    private MessageHandler messageHandler;
    private String username;
    private String currentRoom;
    private boolean connected = false;
    private Scanner scanner;
    private TransferManager transferManager; // gerenciador P2P
    
    public ChatClient() {
        scanner = new Scanner(System.in);
    }
    
    public void start() {
        System.out.println("=== CLIENTE CHAT P2P ===");
        
        // pedir username
        System.out.print("Digite seu username: ");
        username = scanner.nextLine().trim();
        
        if(username.isEmpty()) {
            System.out.println("Username invalido!");
            return;
        }
        
        // conectar ao servidor
        if(connectToServer("localhost", NetworkUtils.SERVER_PORT)) {
            System.out.println("Conectado ao servidor!");
            
            // inicializar sistema P2P
            transferManager = new TransferManager(this);
            transferManager.startFileServer(username);
            
            showHelp();
            
            // iniciar loop de comandos
            commandLoop();
        } else {
            System.out.println("Erro conectando ao servidor!");
        }
    }
    
    private boolean connectToServer(String host, int port) {
        try {
            socket = new Socket(host, port);
            output = new PrintWriter(socket.getOutputStream(), true);
            input = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            
            // iniciar handler de mensagens primeiro
            messageHandler = new MessageHandler(input, this);
            Thread handlerThread = new Thread(messageHandler);
            handlerThread.setDaemon(true);
            handlerThread.start();
            
            // pequeno delay para garantir que handler esteja pronto
            Thread.sleep(100);
            
            // enviar mensagem de conexao
            Message connectMsg = new Message(MessageType.CONNECT, username);
            System.out.println("DEBUG: Enviando CONNECT para " + username);
            sendMessage(connectMsg);
            
            // aguardar um pouco para processar CONNECT
            Thread.sleep(200);
            
            // não marcar como conectado aqui - aguardar ACK do servidor
            // connected = true;  ← REMOVIDO
            return true;
            
        } catch(Exception e) {
            System.out.println("Erro conectando: " + e.getMessage());
            return false;
        }
    }
    
    private void commandLoop() {
        String input;
        while(connected && (input = scanner.nextLine()) != null) {
            
            if(input.trim().isEmpty()) continue;
            
            if(input.startsWith("/")) {
                processCommand(input);
            } else {
                // mensagem normal pra sala
                if(currentRoom != null) {
                    sendRoomMessage(input);
                } else {
                    System.out.println("Entre em uma sala primeiro! Use /join <sala>");
                }
            }
        }
    }
    
    private void processCommand(String cmd) {
        String[] parts = cmd.split(" ", 2);
        String command = parts[0].toLowerCase();
        
        switch(command) {
            case "/join":
                if(parts.length > 1) {
                    joinRoom(parts[1]);
                } else {
                    System.out.println("Uso: /join <sala>");
                }
                break;
                
            case "/leave":
                leaveRoom();
                break;
                
            case "/users":
                listUsers();
                break;
                
            case "/files":
                listFiles();
                break;
                
            case "/upload":
                if(parts.length > 1) {
                    uploadFile(parts[1]);
                } else {
                    System.out.println("Uso: /upload <caminho_do_arquivo>");
                }
                break;
                
            case "/download":
                if(parts.length > 1) {
                    downloadFile(parts[1]);
                } else {
                    System.out.println("Uso: /download <nome_do_arquivo>");
                }
                break;
                
            case "/remove":
                if(parts.length > 1) {
                    removeFile(parts[1]);
                } else {
                    System.out.println("Uso: /remove <nome_do_arquivo>");
                }
                break;
                
            case "/msg":
                if(parts.length > 1) {
                    String[] msgParts = parts[1].split(" ", 2);
                    if(msgParts.length == 2) {
                        sendPrivateMessage(msgParts[0], msgParts[1]);
                    } else {
                        System.out.println("Uso: /msg <usuario> <mensagem>");
                    }
                } else {
                    System.out.println("Uso: /msg <usuario> <mensagem>");
                }
                break;
                
            case "/help":
                showHelp();
                break;
                
            case "/quit":
                disconnect();
                break;
                
            default:
                System.out.println("Comando desconhecido: " + command);
                showHelp();
        }
    }
    
    private void joinRoom(String roomName) {
        Message msg = new Message(MessageType.JOIN_ROOM, username);
        msg.addPayload("room", roomName);
        sendConnectedMessage(msg);
    }
    
    private void leaveRoom() {
        if(currentRoom != null) {
            Message msg = new Message(MessageType.LEAVE_ROOM, username);
            sendConnectedMessage(msg);
            currentRoom = null;
            System.out.println("Saiu da sala");
        } else {
            System.out.println("Voce nao esta em nenhuma sala");
        }
    }
    
    private void sendRoomMessage(String text) {
        Message msg = new Message(MessageType.ROOM_MESSAGE, username);
        msg.addPayload("text", text);
        sendConnectedMessage(msg);
    }
    
    private void sendPrivateMessage(String target, String text) {
        Message msg = new Message(MessageType.PRIVATE_MESSAGE, username);
        msg.addPayload("target", target);
        msg.addPayload("text", text);
        sendConnectedMessage(msg);
    }
    
    private void listUsers() {
        Message msg = new Message(MessageType.LIST_USERS, username);
        sendConnectedMessage(msg);
    }
    
    private void listFiles() {
        Message msg = new Message(MessageType.LIST_FILES, username);
        sendConnectedMessage(msg);
    }
    
    public void sendMessage(Message msg) {
        if(output != null) {  // ← REMOVIDO && connected para permitir CONNECT
            String json = JSONUtils.messageToJSON(msg);
            if(json != null) {
                System.out.println("DEBUG: Enviando JSON: " + json);
                output.println(json);
            }
        } else {
            System.out.println("DEBUG: Output stream nulo!");
        }
    }
    
    // metodo para comandos que precisam estar conectado
    private void sendConnectedMessage(Message msg) {
        if(connected) {
            sendMessage(msg);
        } else {
            System.out.println("ERRO: Aguarde a confirmacao de conexao do servidor");
        }
    }
    
    // callback do MessageHandler
    public void onMessageReceived(Message msg) {
        switch(msg.getType()) {
            case ACK:
                String ackText = (String) msg.getPayloadValue("text");
                if(ackText != null) {
                    if(ackText.contains("Conectado com sucesso")) {
                        connected = true; // ← FIX: marcar como conectado aqui
                        System.out.println(">>> " + ackText);
                        System.out.println("Agora voce pode usar os comandos!");
                    } else if(ackText.contains("Entrou na sala")) {
                        // extrair nome da sala
                        String[] parts = ackText.split(": ");
                        if(parts.length > 1) {
                            currentRoom = parts[1];
                        }
                        System.out.println(">>> " + ackText);
                    } else {
                        System.out.println(">>> " + ackText);
                    }
                }
                break;
                
            case ERROR:
                String error = (String) msg.getPayloadValue("error");
                System.out.println("ERRO: " + error);
                break;
                
            case ROOM_MESSAGE:
                String text = (String) msg.getPayloadValue("text");
                System.out.println("[" + msg.getRoom() + "] " + msg.getSender() + ": " + text);
                break;
                
            case PRIVATE_MESSAGE:
                String privateText = (String) msg.getPayloadValue("text");
                System.out.println("[PRIVADO] " + msg.getSender() + ": " + privateText);
                break;
                
            case SERVER_INFO:
                handleServerInfo(msg);
                break;
                
            case FILE_TRANSFER_INFO:
                handleFileTransferInfo(msg);
                break;
                
            default:
                // ignorar outros tipos
        }
    }
    
    private void handleServerInfo(Message msg) {
        Object users = msg.getPayloadValue("users");
        Object files = msg.getPayloadValue("files");
        String infoText = (String) msg.getPayloadValue("text");
        
        if(users != null) {
            System.out.println("Usuarios online: " + users);
        } else if(files != null) {
            System.out.println("Arquivos disponiveis: " + files);
        } else if(infoText != null) {
            System.out.println(">>> " + infoText);
        }
    }
    
    private void handleFileTransferInfo(Message msg) {
        String fileName = (String) msg.getPayloadValue("fileName");
        String host = (String) msg.getPayloadValue("host");
        Object portObj = msg.getPayloadValue("port");
        Object fileSizeObj = msg.getPayloadValue("fileSize");
        String md5Hash = (String) msg.getPayloadValue("md5Hash");
        
        if(fileName != null && host != null && portObj != null && fileSizeObj != null && md5Hash != null) {
            int port = ((Number) portObj).intValue();
            long fileSize = ((Number) fileSizeObj).longValue();
            
            // criar metadata
            FileMetadata fileInfo = new FileMetadata();
            fileInfo.setFileName(fileName);
            fileInfo.setOwnerIP(host);
            fileInfo.setP2pPort(port);
            fileInfo.setFileSize(fileSize);
            fileInfo.setMd5Hash(md5Hash);
            
            // iniciar download P2P
            if(transferManager != null) {
                transferManager.startDirectDownload(fileInfo);
            }
        }
    }
    
    private void disconnect() {
        connected = false;
        
        // para o servidor P2P
        if(transferManager != null) {
            transferManager.stopFileServer();
        }
        
        if(socket != null) {
            Message disconnectMsg = new Message(MessageType.DISCONNECT, username);
            sendMessage(disconnectMsg);
            
            try {
                socket.close();
            } catch(IOException e) {
                // ignorar
            }
        }
        
        System.out.println("Desconectado!");
        System.exit(0);
    }
    
    private void showHelp() {
        System.out.println("\n=== COMANDOS DISPONIVEIS ===");
        System.out.println("/join <sala>        - Entrar em sala");
        System.out.println("/leave              - Sair da sala atual");
        System.out.println("/users              - Listar usuarios online");
        System.out.println("/files              - Listar arquivos disponiveis");
        System.out.println("/upload <arquivo>   - Compartilhar arquivo (max 5MB)");
        System.out.println("/download <arquivo> - Baixar arquivo P2P");
        System.out.println("/remove <arquivo>   - Remover arquivo compartilhado");
        System.out.println("/msg <user> <texto> - Mensagem privada");
        System.out.println("/help               - Mostrar ajuda");
        System.out.println("/quit               - Sair do chat");
        System.out.println("Digite mensagens normais para chat publico");
        System.out.println("===============================\n");
    }
    
    // metodos P2P
    private void uploadFile(String filePath) {
        if(transferManager == null) {
            System.out.println("Sistema P2P nao inicializado!");
            return;
        }
        
        if(currentRoom == null) {
            System.out.println("Entre em uma sala primeiro!");
            return;
        }
        
        transferManager.uploadFile(filePath);
    }
    
    private void downloadFile(String fileName) {
        if(transferManager == null) {
            System.out.println("Sistema P2P nao inicializado!");
            return;
        }
        
        if(currentRoom == null) {
            System.out.println("Entre em uma sala primeiro!");
            return;
        }
        
        transferManager.downloadFile(fileName);
    }
    
    private void removeFile(String fileName) {
        if(transferManager == null) {
            System.out.println("Sistema P2P nao inicializado!");
            return;
        }
        
        transferManager.removeFile(fileName);
    }
    
    // metodos para integracao com servidor central (chamados pelo TransferManager)
    public void registerFile(FileMetadata metadata) {
        Message msg = new Message(MessageType.REGISTER_FILE, username);
        msg.addPayload("fileName", metadata.getFileName());
        msg.addPayload("fileSize", metadata.getFileSize());
        msg.addPayload("md5Hash", metadata.getMd5Hash());
        msg.addPayload("p2pPort", metadata.getP2pPort());
        msg.addPayload("ownerIP", metadata.getOwnerIP());
        sendConnectedMessage(msg);
        System.out.println("Registrando arquivo no servidor: " + metadata.getFileName());
    }
    
    public FileMetadata requestFileInfo(String fileName) {
        Message msg = new Message(MessageType.REQUEST_FILE, username);
        msg.addPayload("fileName", fileName);
        sendConnectedMessage(msg);
        System.out.println("Solicitando info do arquivo: " + fileName);
        return null; // temporario - servidor deve responder via FILE_TRANSFER_INFO
    }
    
    public void unregisterFile(String fileName) {
        Message msg = new Message(MessageType.UNREGISTER_FILE, username);
        msg.addPayload("fileName", fileName);
        sendConnectedMessage(msg);
        System.out.println("Removendo arquivo do servidor: " + fileName);
    }
    
    public static void main(String[] args) {
        ChatClient client = new ChatClient();
        client.start();
    }
    
    // getters
    public String getUsername() { return username; }
    public String getCurrentRoom() { return currentRoom; }
    public boolean isConnected() { return connected; }
}
