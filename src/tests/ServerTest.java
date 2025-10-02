package tests;

import server.ChatServer;
import protocol.*;
import utils.JSONUtils;
import java.net.*;
import java.io.*;

// teste basico do servidor
public class ServerTest {
    
    public static void main(String[] args) {
        System.out.println("=== TESTE DO SERVIDOR ===");
        
        // iniciar servidor em thread separada
        Thread serverThread = new Thread(() -> {
            ChatServer server = new ChatServer();
            server.start();
        });
        serverThread.setDaemon(true);
        serverThread.start();
        
        // aguardar servidor iniciar
        try {
            Thread.sleep(2000);
        } catch(InterruptedException e) {}
        
        // testar conexao
        testConnection();
        
        System.out.println("Teste concluido!");
    }
    
    static void testConnection() {
        try {
            System.out.println("\n--- Testando Conexao ---");
            
            Socket socket = new Socket("localhost", 8080);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            
            // enviar mensagem de conexao
            Message connectMsg = new Message(MessageType.CONNECT, "testUser");
            String json = JSONUtils.messageToJSON(connectMsg);
            out.println(json);
            
            // ler resposta
            String response = in.readLine();
            System.out.println("Resposta: " + response);
            
            Message responseMsg = JSONUtils.jsonToMessage(response);
            if(responseMsg != null && responseMsg.getType() == MessageType.ACK) {
                System.out.println("✓ Conexao OK");
            } else {
                System.out.println("✗ Erro na conexao");
            }
            
            // testar join room
            Message joinMsg = new Message(MessageType.JOIN_ROOM, "testUser");
            joinMsg.addPayload("room", "general");
            out.println(JSONUtils.messageToJSON(joinMsg));
            
            response = in.readLine();
            System.out.println("Join response: " + response);
            
            // testar mensagem
            Message chatMsg = new Message(MessageType.ROOM_MESSAGE, "testUser");
            chatMsg.addPayload("text", "Ola servidor!");
            out.println(JSONUtils.messageToJSON(chatMsg));
            
            // ler echo da mensagem
            response = in.readLine();
            System.out.println("Echo: " + response);
            
            socket.close();
            
        } catch(Exception e) {
            System.out.println("Erro no teste: " + e.getMessage());
        }
    }
}
