package server;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// classe pra gerenciar salas de chat
public class Room {
    
    private String roomName;
    private Set<String> users; // usuarios na sala
    private List<String> messageHistory; // historico de mensagens
    private long createdTime;
    
    public Room(String name) {
        this.roomName = name;
        this.users = ConcurrentHashMap.newKeySet(); // thread-safe
        this.messageHistory = new ArrayList<>();
        this.createdTime = System.currentTimeMillis();
    }
    
    // adicionar usuario na sala
    public boolean addUser(String username) {
        if(users.add(username)) {
            System.out.println("Usuario " + username + " entrou na sala " + roomName);
            return true;
        }
        return false; // ja estava na sala
    }
    
    // remover usuario
    public boolean removeUser(String username) {
        if(users.remove(username)) {
            System.out.println("Usuario " + username + " saiu da sala " + roomName);
            return true;
        }
        return false;
    }
    
    // verificar se usuario esta na sala
    public boolean hasUser(String username) {
        return users.contains(username);
    }
    
    // pegar lista de usuarios
    public Set<String> getUsers() {
        return new HashSet<>(users); // copia pra evitar modificacao externa
    }
    
    // adicionar mensagem no historico
    public void addMessage(String message) {
        messageHistory.add(message);
        
        // limitar historico a 100 mensagens
        if(messageHistory.size() > 100) {
            messageHistory.remove(0);
        }
    }
    
    // pegar historico
    public List<String> getMessageHistory() {
        return new ArrayList<>(messageHistory);
    }
    
    // info da sala
    public String getRoomInfo() {
        return "Sala: " + roomName + 
               " | Usuarios: " + users.size() + 
               " | Mensagens: " + messageHistory.size();
    }
    
    // verificar se sala esta vazia
    public boolean isEmpty() {
        return users.isEmpty();
    }
    
    // getters
    public String getName() { return roomName; }
    public int getUserCount() { return users.size(); }
    public long getCreatedTime() { return createdTime; }
}
