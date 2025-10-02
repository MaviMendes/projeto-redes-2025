package client;

import protocol.Message;
import utils.JSONUtils;
import java.io.BufferedReader;
import java.io.IOException;

// handler pra processar mensagens do servidor
public class MessageHandler implements Runnable {
    
    private BufferedReader input;
    private ChatClient client;
    private boolean running = true;
    
    public MessageHandler(BufferedReader input, ChatClient client) {
        this.input = input;
        this.client = client;
    }
    
    @Override
    public void run() {
        System.out.println("DEBUG: MessageHandler iniciado");
        try {
            String inputLine;
            while(running && (inputLine = input.readLine()) != null) {
                
                System.out.println("DEBUG: Cliente recebeu: " + inputLine);
                
                // parsear JSON
                Message msg = JSONUtils.jsonToMessage(inputLine);
                if(msg != null) {
                    System.out.println("DEBUG: Mensagem parseada - tipo: " + msg.getType());
                    // repassar pro cliente
                    client.onMessageReceived(msg);
                } else {
                    System.out.println("Mensagem invalida do servidor: " + inputLine);
                }
            }
            
        } catch(IOException e) {
            if(running) {
                System.out.println("DEBUG: IOException no MessageHandler: " + e.getMessage());
                System.out.println("Conexao com servidor perdida: " + e.getMessage());
            }
        }
        
        System.out.println("DEBUG: MessageHandler parado");
    }
    
    public void stop() {
        running = false;
    }
}
