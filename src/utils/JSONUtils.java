package utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import protocol.Message;

// classe pra lidar com JSON
public class JSONUtils {
    
    private static ObjectMapper mapper = new ObjectMapper(); // singleton meio zuado mas funciona
    
    // converter message pra JSON
    public static String messageToJSON(Message msg) {
        try {
            return mapper.writeValueAsString(msg);
        } catch(Exception e) {
            System.out.println("Erro convertendo pra JSON: " + e.getMessage());
            return null;
        }
    }
    
    // converter JSON pra message
    public static Message jsonToMessage(String json) {
        try {
            return mapper.readValue(json, Message.class);
        } catch(Exception e) {
            System.out.println("Erro lendo JSON: " + e.getMessage());
            return null;
        }
    }
    
    // metodo generico pra qualquer objeto
    public static String toJSON(Object obj) {
        try {
            return mapper.writeValueAsString(obj);
        } catch(Exception e) {
            return null;
        }
    }
    
    // converter JSON pra objeto
    public static <T> T fromJSON(String json, Class<T> clazz) {
        try {
            return mapper.readValue(json, clazz);
        } catch(Exception e) {
            return null;
        }
    }
}
