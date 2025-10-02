package client;

import protocol.*;
import java.net.*;
import java.io.*;

// cliente p2p pra baixar arquivos diretamente de outros clientes
public class FileClient {
    
    private String targetHost;
    private int targetPort;
    
    public FileClient(String host, int port) {
        this.targetHost = host;
        this.targetPort = port;
    }
    
    // baixa arquivo do cliente remoto
    public boolean downloadFile(String fileName, String savePath) {
        Socket socket = null;
        try {
            System.out.println("[P2P] Conectando a " + targetHost + ":" + targetPort);
            socket = new Socket(targetHost, targetPort);
            
            PrintWriter output = new PrintWriter(socket.getOutputStream(), true);
            DataInputStream input = new DataInputStream(socket.getInputStream());
            
            // solicita arquivo
            output.println(fileName);
            
            // le tamanho do arquivo
            long fileSize = input.readLong();
            
            if(fileSize == -1) {
                System.out.println("[P2P] Arquivo nao encontrado no cliente remoto");
                return false;
            }
            
            System.out.println("[P2P] Baixando " + fileName + " (" + fileSize + " bytes)");
            
            // cria arquivo local
            File localFile = new File(savePath, fileName);
            FileOutputStream fos = new FileOutputStream(localFile);
            
            // baixa arquivo com progresso
            byte[] buffer = new byte[4096];
            long totalBytesRead = 0;
            int bytesRead;
            
            while(totalBytesRead < fileSize) {
                int toRead = (int) Math.min(buffer.length, fileSize - totalBytesRead);
                bytesRead = input.read(buffer, 0, toRead);
                
                if(bytesRead == -1) break;
                
                fos.write(buffer, 0, bytesRead);
                totalBytesRead += bytesRead;
                
                // mostra progresso a cada 10%
                int progress = (int) ((totalBytesRead * 100) / fileSize);
                if(progress % 10 == 0 && totalBytesRead > 0) {
                    System.out.println("[P2P] Progresso: " + progress + "%");
                }
            }
            
            fos.close();
            
            if(totalBytesRead == fileSize) {
                System.out.println("[P2P] Download concluido: " + fileName);
                
                // verifica MD5 se possivel
                String calculatedMD5 = FileUtils.calculateMD5(localFile);
                System.out.println("[P2P] MD5 do arquivo: " + calculatedMD5);
                
                return true;
            } else {
                System.out.println("[P2P] Erro: download incompleto");
                localFile.delete(); // remove arquivo corrompido
                return false;
            }
            
        } catch(IOException e) {
            System.err.println("[P2P] Erro no download: " + e.getMessage());
            return false;
        } finally {
            try {
                if(socket != null) socket.close();
            } catch(IOException e) {
                // ignora
            }
        }
    }
    
    // testa conexao com cliente remoto
    public boolean testConnection() {
        try {
            Socket testSocket = new Socket();
            testSocket.connect(new InetSocketAddress(targetHost, targetPort), 5000); // timeout 5s
            testSocket.close();
            return true;
        } catch(IOException e) {
            return false;
        }
    }
}
