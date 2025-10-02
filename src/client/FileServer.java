package client;

import protocol.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

// mini servidor p2p que roda em cada cliente
// serve arquivos pra outros clientes baixarem
public class FileServer extends Thread {
    
    private ServerSocket serverSocket;
    private int port;
    private boolean running = false;
    private Map<String, File> availableFiles; // nome -> arquivo
    private String clientUsername;
    
    public FileServer(String username) {
        this.clientUsername = username;
        this.availableFiles = new ConcurrentHashMap<>();
        this.port = findAvailablePort();
    }
    
    // acha uma porta livre entre 9000-9999
    private int findAvailablePort() {
        for(int p = 9000; p < 10000; p++) {
            try {
                ServerSocket test = new ServerSocket(p);
                test.close();
                return p;
            } catch(IOException e) {
                // porta ocupada, tenta proxima
            }
        }
        return 9000; // fallback
    }
    
    public void startServer() {
        try {
            serverSocket = new ServerSocket(port);
            running = true;
            this.start(); // inicia thread
            System.out.println("[P2P] FileServer iniciado na porta " + port);
        } catch(IOException e) {
            System.err.println("Erro iniciando FileServer: " + e.getMessage());
        }
    }
    
    public void stopServer() {
        running = false;
        try {
            if(serverSocket != null) {
                serverSocket.close();
            }
        } catch(IOException e) {
            // ignora
        }
    }
    
    @Override
    public void run() {
        while(running) {
            try {
                Socket clientSocket = serverSocket.accept();
                // processa cada request em thread separada
                new FileRequestHandler(clientSocket).start();
            } catch(IOException e) {
                if(running) {
                    System.err.println("Erro no FileServer: " + e.getMessage());
                }
            }
        }
    }
    
    // adiciona arquivo pra ser servido
    public boolean addFile(File file) {
        if(file.exists() && file.isFile()) {
            availableFiles.put(file.getName(), file);
            System.out.println("[P2P] Arquivo disponibilizado: " + file.getName());
            return true;
        }
        return false;
    }
    
    // remove arquivo
    public void removeFile(String fileName) {
        availableFiles.remove(fileName);
        System.out.println("[P2P] Arquivo removido: " + fileName);
    }
    
    public int getPort() {
        return port;
    }
    
    // thread que trata cada request de arquivo
    private class FileRequestHandler extends Thread {
        private Socket socket;
        
        public FileRequestHandler(Socket socket) {
            this.socket = socket;
        }
        
        @Override
        public void run() {
            try {
                BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                DataOutputStream output = new DataOutputStream(socket.getOutputStream());
                
                // le nome do arquivo solicitado
                String fileName = input.readLine();
                
                File file = availableFiles.get(fileName);
                if(file != null && file.exists()) {
                    // envia tamanho do arquivo primeiro
                    output.writeLong(file.length());
                    
                    // envia arquivo
                    FileInputStream fis = new FileInputStream(file);
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    
                    while((bytesRead = fis.read(buffer)) != -1) {
                        output.write(buffer, 0, bytesRead);
                    }
                    
                    fis.close();
                    System.out.println("[P2P] Arquivo enviado: " + fileName);
                } else {
                    // arquivo nao encontrado
                    output.writeLong(-1);
                }
                
                socket.close();
            } catch(IOException e) {
                System.err.println("Erro enviando arquivo: " + e.getMessage());
            }
        }
    }
}
