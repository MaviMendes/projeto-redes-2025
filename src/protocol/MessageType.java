package protocol;

// TODO: adicionar mais comentarios depois
public enum MessageType {
    // conexao
    CONNECT,          
    DISCONNECT,       
    HEARTBEAT,        
    
    // chat stuff
    JOIN_ROOM,        
    LEAVE_ROOM,       
    ROOM_MESSAGE,     
    PRIVATE_MESSAGE,  
    LIST_USERS,       
    
    // files
    REGISTER_FILE,    
    UNREGISTER_FILE,  
    LIST_FILES,       
    REQUEST_FILE,     
    FILE_TRANSFER_INFO, 
    
    // responses
    ACK,              
    ERROR,            
    SERVER_INFO       
}
