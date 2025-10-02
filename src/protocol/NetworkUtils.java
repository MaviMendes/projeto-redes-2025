package protocol;

import java.net.*;
import java.io.*;

public class NetworkUtils {
    
    public static final int SERVER_PORT = 8080;
    public static final int P2P_PORT_START = 9000;
    public static final int P2P_PORT_END = 9999;
    public static final int TIMEOUT = 30000; // 30 segundos
    
    // pegar IP local
    public static String getLocalIP() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch(Exception e) {
            return "127.0.0.1"; // fallback
        }
    }
    
    // verificar se porta esta disponivel
    public static boolean isPortAvailable(int port) {
        try {
            ServerSocket ss = new ServerSocket(port);
            ss.close();
            return true;
        } catch(IOException e) {
            return false;
        }
    }
    
    // encontrar porta P2P disponivel
    public static int findAvailableP2PPort() {
        for(int port = P2P_PORT_START; port <= P2P_PORT_END; port++) {
            if(isPortAvailable(port)) {
                return port;
            }
        }
        return -1; // nenhuma porta disponivel
    }
    
    // enviar dados via socket
    public static boolean sendData(Socket socket, String data) {
        try {
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            out.println(data);
            return true;
        } catch(IOException e) {
            return false;
        }
    }
    
    // receber dados do socket
    public static String receiveData(Socket socket) {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            return in.readLine();
        } catch(IOException e) {
            return null;
        }
    }
    
    // criar socket com timeout
    public static Socket createSocket(String host, int port) {
        try {
            Socket socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), TIMEOUT);
            return socket;
        } catch(IOException e) {
            return null;
        }
    }
}
