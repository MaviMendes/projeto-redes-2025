package client;

import protocol.*;
import utils.JSONUtils;
import java.net.*;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// gerenciador de conexao com servidor
public class ConnectionManager {
    
    private Socket socket;
    private PrintWriter output;
    private BufferedReader input;
    private String serverHost;
    private int serverPort;
    private String username;
    private boolean connected = false;
    private ScheduledExecutorService heartbeatScheduler;
    
    public ConnectionManager(String username) {
        this.username = username;
        this.heartbeatScheduler = Executors.newSingleThreadScheduledExecutor();
    }
    
    // conectar ao servidor
    public boolean connect(String host, int port) {
        try {
            this.serverHost = host;
            this.serverPort = port;
            
            socket = new Socket(host, port);
            socket.setSoTimeout(NetworkUtils.TIMEOUT);
            
            output = new PrintWriter(socket.getOutputStream(), true);
            input = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            
            // enviar mensagem de conexao
            Message connectMsg = new Message(MessageType.CONNECT, username);
            sendMessage(connectMsg);
            
            // aguardar confirmacao
            String response = input.readLine();
            Message responseMsg = JSONUtils.jsonToMessage(response);
            
            if(responseMsg != null && responseMsg.getType() == MessageType.ACK) {
                connected = true;
                startHeartbeat();
                System.out.println("Conectado com sucesso!");
                return true;
            } else {
                System.out.println("Falha na autenticacao");
                return false;
            }
            
        } catch(IOException e) {
            System.out.println("Erro conectando: " + e.getMessage());
            return false;
        }
    }
    
    // desconectar
    public void disconnect() {
        connected = false;
        
        if(heartbeatScheduler != null) {
            heartbeatScheduler.shutdown();
        }
        
        if(socket != null && !socket.isClosed()) {
            try {
                // enviar mensagem de desconexao
                Message disconnectMsg = new Message(MessageType.DISCONNECT, username);
                sendMessage(disconnectMsg);
                
                socket.close();
            } catch(IOException e) {
                // ignorar erro na desconexao
            }
        }
        
        System.out.println("Desconectado do servidor");
    }
    
    // enviar mensagem
    public boolean sendMessage(Message msg) {
        if(!connected || output == null) {
            return false;
        }
        
        try {
            String json = JSONUtils.messageToJSON(msg);
            if(json != null) {
                output.println(json);
                return true;
            }
        } catch(Exception e) {
            System.out.println("Erro enviando mensagem: " + e.getMessage());
        }
        
        return false;
    }
    
    // receber mensagem
    public Message receiveMessage() {
        if(!connected || input == null) {
            return null;
        }
        
        try {
            String json = input.readLine();
            if(json != null) {
                return JSONUtils.jsonToMessage(json);
            }
        } catch(IOException e) {
            if(connected) {
                System.out.println("Erro recebendo mensagem: " + e.getMessage());
                // tentar reconectar
                reconnect();
            }
        }
        
        return null;
    }
    
    // iniciar heartbeat
    private void startHeartbeat() {
        heartbeatScheduler.scheduleAtFixedRate(() -> {
            if(connected) {
                Message heartbeat = new Message(MessageType.HEARTBEAT, username);
                if(!sendMessage(heartbeat)) {
                    System.out.println("Falha no heartbeat - tentando reconectar...");
                    reconnect();
                }
            }
        }, 30, 30, TimeUnit.SECONDS); // a cada 30 segundos
    }
    
    // tentar reconectar
    private void reconnect() {
        System.out.println("Tentando reconectar...");
        
        disconnect();
        
        // aguardar um pouco
        try {
            Thread.sleep(2000);
        } catch(InterruptedException e) {}
        
        // tentar conectar novamente
        if(connect(serverHost, serverPort)) {
            System.out.println("Reconectado com sucesso!");
        } else {
            System.out.println("Falha na reconexao");
        }
    }
    
    // verificar se esta conectado
    public boolean isConnected() {
        return connected && socket != null && !socket.isClosed();
    }
    
    // getters
    public String getServerHost() { return serverHost; }
    public int getServerPort() { return serverPort; }
    public BufferedReader getInput() { return input; }
}
