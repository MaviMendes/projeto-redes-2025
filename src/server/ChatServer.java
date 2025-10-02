package server;

import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import protocol.*;

// servidor principal do chat
public class ChatServer {
    
    private ServerSocket serverSocket;
    private boolean running = false;
    private ExecutorService threadPool;
    private HeartbeatMonitor heartbeatMonitor;
    private PrintWriter logWriter;
    
    // listas pra gerenciar clientes e salas
    public static Map<String, ClientHandler> connectedClients = new ConcurrentHashMap<>();
    public static Map<String, Room> rooms = new ConcurrentHashMap<>();
    public static FileRegistry fileRegistry = new FileRegistry();
    
    public ChatServer() {
        threadPool = Executors.newCachedThreadPool(); // pool de threads
        heartbeatMonitor = new HeartbeatMonitor();
        setupLogging();
    }
    
    private void setupLogging() {
        try {
            // criar diretorio de logs se nao existir
            File logsDir = new File("logs");
            if (!logsDir.exists()) {
                logsDir.mkdirs();
            }
            
            // nome do arquivo com timestamp
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
            String logFileName = "logs/servidor-" + timestamp + ".log";
            
            logWriter = new PrintWriter(new FileWriter(logFileName), true);
            
            // criar um PrintStream que escreve tanto no console quanto no arquivo
            PrintStream originalOut = System.out;
            System.setOut(new PrintStream(new OutputStream() {
                @Override
                public void write(int b) throws IOException {
                    originalOut.write(b);  // console
                    logWriter.write(b);    // arquivo
                    logWriter.flush();
                }
            }));
            
            // documentar protocolo no inicio do log
            logProtocolDocumentation();
            
        } catch(IOException e) {
            System.err.println("Erro configurando logging: " + e.getMessage());
        }
    }
    
    private void logProtocolDocumentation() {
        System.out.println("================================================================================");
        System.out.println("                    DOCUMENTACAO DO PROTOCOLO DE REDE");
        System.out.println("================================================================================");
        System.out.println("PROTOCOLO: TCP/IP Socket Programming");
        System.out.println("PORTA SERVIDOR: 8080");
        System.out.println("FORMATO MENSAGENS: JSON sobre TCP");
        System.out.println("ENCODING: UTF-8");
        System.out.println("");
        System.out.println("TIPOS DE MENSAGEM SUPORTADOS:");
        System.out.println("- CONNECT: Cliente solicita conexao ao servidor");
        System.out.println("- JOIN_ROOM: Cliente entra em sala de chat");
        System.out.println("- LEAVE_ROOM: Cliente sai da sala atual");
        System.out.println("- ROOM_MESSAGE: Mensagem publica na sala");
        System.out.println("- PRIVATE_MESSAGE: Mensagem privada entre usuarios");
        System.out.println("- LIST_USERS: Solicita lista de usuarios online");
        System.out.println("- LIST_FILES: Solicita lista de arquivos disponiveis");
        System.out.println("- REGISTER_FILE: Registra arquivo para compartilhamento P2P");
        System.out.println("- REQUEST_FILE: Solicita download de arquivo P2P");
        System.out.println("- ACK: Confirmacao de operacao bem-sucedida");
        System.out.println("- ERROR: Notificacao de erro");
        System.out.println("- SERVER_INFO: Informacoes do servidor para cliente");
        System.out.println("- HEARTBEAT: Verificacao de conexao ativa");
        System.out.println("- DISCONNECT: Cliente solicita desconexao");
        System.out.println("");
        System.out.println("ESTRUTURA JSON DAS MENSAGENS:");
        System.out.println("{");
        System.out.println("  \"type\": \"TIPO_MENSAGEM\",");
        System.out.println("  \"sender\": \"nome_usuario\",");
        System.out.println("  \"room\": \"nome_sala\",");
        System.out.println("  \"timestamp\": 1234567890123,");
        System.out.println("  \"payload\": { dados_especificos }");
        System.out.println("}");
        System.out.println("");
        System.out.println("FLUXO DE COMUNICACAO:");
        System.out.println("1. Cliente conecta via TCP socket na porta 8080");
        System.out.println("2. Cliente envia CONNECT com username");
        System.out.println("3. Servidor responde com ACK de confirmacao");
        System.out.println("4. Cliente pode enviar comandos (JOIN_ROOM, mensagens, etc)");
        System.out.println("5. Servidor processa e responde/broadcast conforme necessario");
        System.out.println("6. Conexao mantida ate DISCONNECT ou timeout");
        System.out.println("================================================================================");
        System.out.println("=== LOG INICIADO EM " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " ===");
        System.out.println("");
    }
    
    public void start() {
        try {
            serverSocket = new ServerSocket(NetworkUtils.SERVER_PORT);
            running = true;
            
            System.out.println("=== SERVIDOR CHAT P2P ===");
            System.out.println("Servidor iniciado na porta " + NetworkUtils.SERVER_PORT);
            System.out.println("Aguardando conexoes...");
            
            // criar sala default
            rooms.put("general", new Room("general"));
            
            // iniciar monitor de heartbeat
            heartbeatMonitor.start();
            
            while(running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    
                    // criar handler pra cliente
                    ClientHandler handler = new ClientHandler(clientSocket, this);
                    threadPool.execute(handler);
                    
                    System.out.println("Nova conexao de: " + clientSocket.getInetAddress());
                    
                } catch(IOException e) {
                    if(running) {
                        System.out.println("Erro aceitando conexao: " + e.getMessage());
                    }
                }
            }
            
        } catch(IOException e) {
            System.out.println("Erro iniciando servidor: " + e.getMessage());
        }
    }
    
    public void stop() {
        running = false;
        try {
            if(serverSocket != null) serverSocket.close();
            threadPool.shutdown();
            heartbeatMonitor.stop();
            
            System.out.println("=== SERVIDOR PARADO ===");
            
            if(logWriter != null) {
                logWriter.close();
            }
            
            System.out.println("Servidor parado.");
        } catch(IOException e) {
            System.out.println("Erro parando servidor: " + e.getMessage());
        }
    }
    
    // broadcast message pra todos na sala
    public static void broadcastToRoom(String roomName, Message message) {
        System.out.println("DEBUG: Broadcasting para sala '" + roomName + "' - tipo: " + message.getType());
        Room room = rooms.get(roomName);
        if(room != null) {
            System.out.println("DEBUG: Sala encontrada com " + room.getUsers().size() + " usuarios");
            for(String username : room.getUsers()) {
                ClientHandler client = connectedClients.get(username);
                if(client != null) {
                    System.out.println("DEBUG: Enviando para usuario: " + username);
                    client.sendMessage(message);
                } else {
                    System.out.println("DEBUG: Cliente nao encontrado para usuario: " + username);
                }
            }
        } else {
            System.out.println("DEBUG: Sala '" + roomName + "' nao encontrada!");
        }
    }
    
    // enviar message privada
    public static void sendPrivateMessage(String targetUser, Message message) {
        System.out.println("DEBUG: Enviando mensagem privada para: " + targetUser);
        ClientHandler client = connectedClients.get(targetUser);
        if(client != null) {
            System.out.println("DEBUG: Cliente encontrado, enviando mensagem");
            client.sendMessage(message);
        } else {
            System.out.println("DEBUG: Cliente '" + targetUser + "' nao encontrado para mensagem privada");
        }
    }
    
    public static void main(String[] args) {
        ChatServer server = new ChatServer();
        
        // shutdown hook pra parar servidor
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nParando servidor...");
            server.stop();
        }));
        
        server.start();
    }
}
