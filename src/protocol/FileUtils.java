package protocol;

import java.io.*;
import java.security.MessageDigest;
import java.nio.file.Files;
import java.nio.file.Path;

public class FileUtils {
    
    // calcular hash MD5 de um arquivo
    public static String calculateMD5(File file) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            FileInputStream fis = new FileInputStream(file);
            byte[] buffer = new byte[8192];
            int bytesRead;
            
            while((bytesRead = fis.read(buffer)) != -1) {
                md.update(buffer, 0, bytesRead);
            }
            fis.close();
            
            byte[] hash = md.digest();
            StringBuilder sb = new StringBuilder();
            for(byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch(Exception e) {
            e.printStackTrace(); // bad practice mas funciona
            return null;
        }
    }
    
    // verificar se arquivo existe e eh valido
    public static boolean validateFile(String filePath) {
        File f = new File(filePath);
        return f.exists() && f.isFile() && f.length() <= 5 * 1024 * 1024; // max 5MB
    }
    
    // copiar arquivo
    public static boolean copyFile(String source, String dest) {
        try {
            Files.copy(Path.of(source), Path.of(dest));
            return true;
        } catch(Exception e) {
            System.out.println("Erro copiando arquivo: " + e.getMessage());
            return false;
        }
    }
    
    // ler arquivo como bytes
    public static byte[] readFileBytes(String filePath) {
        try {
            return Files.readAllBytes(Path.of(filePath));
        } catch(IOException e) {
            return null;
        }
    }
    
    // escrever bytes em arquivo
    public static boolean writeFileBytes(String filePath, byte[] data) {
        try {
            Files.write(Path.of(filePath), data);
            return true;
        } catch(IOException e) {
            return false;
        }
    }
}
