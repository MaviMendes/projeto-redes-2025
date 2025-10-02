package tests;

import protocol.*;
import utils.JSONUtils;

// teste basico do protocolo
public class ProtocolTest {
    
    public static void main(String[] args) {
        System.out.println("=== Testando Protocolo ===");
        
        // teste 1: message basica
        testBasicMessage();
        
        // teste 2: message com payload
        testMessageWithPayload();
        
        // teste 3: file metadata
        testFileMetadata();
        
        System.out.println("Testes concluidos!");
    }
    
    static void testBasicMessage() {
        System.out.println("\n--- Teste Message Basica ---");
        
        Message msg = new Message(MessageType.CONNECT, "user123");
        msg.setRoom("general");
        
        String json = JSONUtils.messageToJSON(msg);
        System.out.println("JSON: " + json);
        
        Message parsed = JSONUtils.jsonToMessage(json);
        System.out.println("Parsed: " + parsed);
        
        // verificacao simples
        if(parsed != null && parsed.getType() == MessageType.CONNECT) {
            System.out.println("✓ OK");
        } else {
            System.out.println("✗ ERRO");
        }
    }
    
    static void testMessageWithPayload() {
        System.out.println("\n--- Teste Message com Payload ---");
        
        Message msg = new Message(MessageType.ROOM_MESSAGE, "user456");
        msg.setRoom("general");
        msg.addPayload("text", "Ola pessoal!");
        msg.addPayload("timestamp", System.currentTimeMillis());
        
        String json = JSONUtils.messageToJSON(msg);
        System.out.println("JSON: " + json);
        
        Message parsed = JSONUtils.jsonToMessage(json);
        if(parsed != null && "Ola pessoal!".equals(parsed.getPayloadValue("text"))) {
            System.out.println("✓ OK");
        } else {
            System.out.println("✗ ERRO");
        }
    }
    
    static void testFileMetadata() {
        System.out.println("\n--- Teste FileMetadata ---");
        
        FileMetadata file = new FileMetadata("test.txt", 1024, "abc123def456");
        file.ownerUser = "user789";
        file.p2pPort = 9001;
        
        String json = JSONUtils.toJSON(file);
        System.out.println("JSON: " + json);
        
        FileMetadata parsed = JSONUtils.fromJSON(json, FileMetadata.class);
        if(parsed != null && parsed.fileName.equals("test.txt")) {
            System.out.println("✓ OK");
        } else {
            System.out.println("✗ ERRO");
        }
    }
}
