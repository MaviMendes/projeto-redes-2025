package server;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// monitor de heartbeat pra detectar clientes desconectados
public class HeartbeatMonitor {
    
    private ScheduledExecutorService scheduler;
    private static final long HEARTBEAT_TIMEOUT = 90000; // 90 segundos
    
    public HeartbeatMonitor() {
        scheduler = Executors.newSingleThreadScheduledExecutor();
    }
    
    public void start() {
        // verificar a cada 30 segundos
        scheduler.scheduleAtFixedRate(this::checkHeartbeats, 30, 30, TimeUnit.SECONDS);
        System.out.println("Monitor de heartbeat iniciado");
    }
    
    private void checkHeartbeats() {
        long currentTime = System.currentTimeMillis();
        
        // verificar todos os clientes conectados
        ChatServer.connectedClients.values().removeIf(client -> {
            if(currentTime - client.getLastHeartbeat() > HEARTBEAT_TIMEOUT) {
                System.out.println("Cliente " + client.getUsername() + " timeout - removendo");
                // forcar desconexao
                try {
                    // cliente sera removido automaticamente pelo ClientHandler
                    return true;
                } catch(Exception e) {
                    return true;
                }
            }
            return false;
        });
    }
    
    public void stop() {
        if(scheduler != null) {
            scheduler.shutdown();
            System.out.println("Monitor de heartbeat parado");
        }
    }
}
