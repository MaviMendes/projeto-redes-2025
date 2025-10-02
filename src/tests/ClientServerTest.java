package tests;

import server.ChatServer;
import client.ChatClient;
import protocol.*;
import utils.JSONUtils;
import java.net.*;
import java.io.*;

// teste integrado cliente-servidor
public class ClientServerTest {
    
    public static void main(String[] args) {
        System.out.println("=== TESTE CLIENTE-SERVIDOR ===");
        
        // iniciar servidor
        Thread serverThread = new Thread(() -> {
            ChatServer server = new ChatServer();
            server.start();
        });
        serverThread.setDaemon(true);
        serverThread.start();
        
        // aguardar servidor iniciar
        try {
            Thread.sleep(3000);
            System.out.println("Servidor iniciado, testando cliente...");
        } catch(InterruptedException e) {}
        
        // testar cliente automatico
        testAutomaticClient();
        
        System.out.println("\nTeste automatico concluido!");
        System.out.println("Agora voce pode testar manualmente executando ChatClient");
    }
    
    static void testAutomaticClient() {
        try {
            System.out.println("\n--- Teste Automatico do Cliente ---");
            
            // conectar
            Socket socket = new Socket("localhost", 8080);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            
            // 1. conectar
            Message connectMsg = new Message(MessageType.CONNECT, "testBot");
            out.println(JSONUtils.messageToJSON(connectMsg));
            String response = in.readLine();
            System.out.println("1. Connect: " + response);
            
            // 2. join room
            Message joinMsg = new Message(MessageType.JOIN_ROOM, "testBot");
            joinMsg.addPayload("room", "general");
            out.println(JSONUtils.messageToJSON(joinMsg));
            response = in.readLine();
            System.out.println("2. Join: " + response);
            
            // 3. enviar mensagem
            Message chatMsg = new Message(MessageType.ROOM_MESSAGE, "testBot");
            chatMsg.addPayload("text", "Ola! Sou um bot de teste");
            out.println(JSONUtils.messageToJSON(chatMsg));
            response = in.readLine();
            System.out.println("3. Chat echo: " + response);
            
            // 4. listar usuarios
            Message listMsg = new Message(MessageType.LIST_USERS, "testBot");
            out.println(JSONUtils.messageToJSON(listMsg));
            response = in.readLine();
            System.out.println("4. Users: " + response);
            
            // 5. listar arquivos
            Message filesMsg = new Message(MessageType.LIST_FILES, "testBot");
            out.println(JSONUtils.messageToJSON(filesMsg));
            response = in.readLine();
            System.out.println("5. Files: " + response);
            
            // 6. desconectar
            Message disconnectMsg = new Message(MessageType.DISCONNECT, "testBot");
            out.println(JSONUtils.messageToJSON(disconnectMsg));
            
            socket.close();
            System.out.println("6. Desconectado");
            
        } catch(Exception e) {
            System.out.println("Erro no teste: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
