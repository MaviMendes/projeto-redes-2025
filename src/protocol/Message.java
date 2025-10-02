package protocol;

import java.util.HashMap;
import java.util.Map;

// classe principal de mensagem
public class Message {
    private MessageType type;
    private String sender;
    private String room;
    private long timestamp;
    private Map<String, Object> payload;
    
    // construtor vazio pra jackson
    public Message() {
        this.payload = new HashMap<>();
    }
    
    // construtor com parametros
    public Message(MessageType type, String sender) {
        this.type = type;
        this.sender = sender;
        this.timestamp = System.currentTimeMillis();
        this.payload = new HashMap<>();
    }
    
    // getters e setters
    public MessageType getType() { return type; }
    public void setType(MessageType type) { this.type = type; }
    
    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }
    
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    
    public Map<String, Object> getPayload() { return payload; }
    public void setPayload(Map<String, Object> payload) { this.payload = payload; }
    
    // metodo helper pra adicionar dados no payload
    public void addPayload(String key, Object value) {
        if(payload == null) payload = new HashMap<>();
        payload.put(key, value);
    }
    
    // pegar valor do payload
    public Object getPayloadValue(String key) {
        return payload != null ? payload.get(key) : null;
    }
    
    @Override
    public String toString() {
        return "Message{" +
                "type=" + type +
                ", sender='" + sender + '\'' +
                ", room='" + room + '\'' +
                ", timestamp=" + timestamp +
                ", payload=" + payload +
                '}';
    }
}
