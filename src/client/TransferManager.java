package client;

import protocol.*;
import java.io.File;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

// gerencia uploads e downloads P2P
// coordena com servidor central pra descobrir clientes
public class TransferManager {
    
    private FileServer fileServer;
    private ChatClient chatClient;
    private Map<String, FileMetadata> myFiles; // arquivos que eu compartilho
    private String downloadDir;
    
    public TransferManager(ChatClient client) {
        this.chatClient = client;
        this.myFiles = new ConcurrentHashMap<>();
        this.downloadDir = "./downloads/"; // pasta padrao pra downloads
        
        // cria pasta de downloads se nao existir
        File dir = new File(downloadDir);
        if(!dir.exists()) {
            dir.mkdirs();
        }
    }
    
    // inicia o servidor P2P local
    public void startFileServer(String username) {
        fileServer = new FileServer(username);
        fileServer.startServer();
    }
    
    // para o servidor P2P
    public void stopFileServer() {
        if(fileServer != null) {
            fileServer.stopServer();
        }
    }
    
    // faz upload de um arquivo (disponibiliza pra outros)
    public boolean uploadFile(String filePath) {
        File file = new File(filePath);
        
        if(!file.exists() || !file.isFile()) {
            System.out.println("Arquivo nao encontrado: " + filePath);
            return false;
        }
        
        // verifica tamanho (max 5MB como especificado)
        long maxSize = 5 * 1024 * 1024; // 5MB
        if(file.length() > maxSize) {
            System.out.println("Arquivo muito grande! Maximo: 5MB");
            return false;
        }
        
        try {
            // calcula MD5
            String md5 = FileUtils.calculateMD5(file);
            
            // cria metadata
            FileMetadata metadata = new FileMetadata();
            metadata.setFileName(file.getName());
            metadata.setFileSize(file.length());
            metadata.setMd5Hash(md5);
            metadata.setOwner(chatClient.getUsername());
            metadata.setP2pPort(fileServer.getPort());
            metadata.setOwnerIP(NetworkUtils.getLocalIP()); // adiciona IP local
            
            // adiciona ao servidor local
            fileServer.addFile(file);
            myFiles.put(file.getName(), metadata);
            
            // registra no servidor central
            chatClient.registerFile(metadata);
            
            System.out.println("Arquivo disponibilizado: " + file.getName() + " (MD5: " + md5 + ")");
            return true;
            
        } catch(Exception e) {
            System.err.println("Erro fazendo upload: " + e.getMessage());
            return false;
        }
    }
    
    // baixa arquivo de outro cliente
    public boolean downloadFile(String fileName) {
        System.out.println("Solicitando info de transferencia para: " + fileName);
        
        // solicita info do servidor central - resposta vira via FILE_TRANSFER_INFO
        chatClient.requestFileInfo(fileName);
        return true; // o download real acontece no startDirectDownload
    }
    
    // inicia download direto com info do servidor
    public boolean startDirectDownload(FileMetadata fileInfo) {
        String targetHost = fileInfo.getOwnerIP();
        int targetPort = fileInfo.getP2pPort();
        String fileName = fileInfo.getFileName();
        
        System.out.println("[P2P] Iniciando download de " + fileName + " de " + targetHost + ":" + targetPort);
        
        FileClient client = new FileClient(targetHost, targetPort);
        
        // testa conexao primeiro
        if(!client.testConnection()) {
            System.out.println("Nao foi possivel conectar ao cliente " + targetHost + ":" + targetPort);
            return false;
        }
        
        // faz download
        boolean success = client.downloadFile(fileName, downloadDir);
        
        if(success) {
            // verifica MD5
            File downloadedFile = new File(downloadDir, fileName);
            try {
                String calculatedMD5 = FileUtils.calculateMD5(downloadedFile);
                if(calculatedMD5.equals(fileInfo.getMd5Hash())) {
                    System.out.println("Download verificado com sucesso! MD5 OK");
                } else {
                    System.out.println("AVISO: MD5 nao confere! Arquivo pode estar corrompido");
                }
            } catch(Exception e) {
                System.out.println("Erro verificando MD5: " + e.getMessage());
            }
        }
        
        return success;
    }
    
    // remove arquivo compartilhado
    public boolean removeFile(String fileName) {
        FileMetadata metadata = myFiles.get(fileName);
        if(metadata == null) {
            System.out.println("Voce nao esta compartilhando este arquivo");
            return false;
        }
        
        // remove do servidor local
        fileServer.removeFile(fileName);
        myFiles.remove(fileName);
        
        // remove do servidor central
        chatClient.unregisterFile(fileName);
        
        System.out.println("Arquivo removido do compartilhamento: " + fileName);
        return true;
    }
    
    public int getFileServerPort() {
        return fileServer != null ? fileServer.getPort() : -1;
    }
    
    public String getDownloadDir() {
        return downloadDir;
    }
}
