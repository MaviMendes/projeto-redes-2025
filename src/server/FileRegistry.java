package server;

import protocol.FileMetadata;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

// registro de arquivos compartilhados
public class FileRegistry {
    
    // mapa: sala -> lista de arquivos
    private Map<String, List<FileMetadata>> roomFiles;
    
    // mapa: usuario -> lista de arquivos dele
    private Map<String, List<FileMetadata>> userFiles;
    
    public FileRegistry() {
        roomFiles = new ConcurrentHashMap<>();
        userFiles = new ConcurrentHashMap<>();
    }
    
    // registrar arquivo
    public boolean registerFile(String room, String user, FileMetadata file) {
        if(file == null || !file.isValid()) {
            return false;
        }
        
        file.ownerUser = user;
        
        // adicionar na sala
        roomFiles.computeIfAbsent(room, k -> new ArrayList<>()).add(file);
        
        // adicionar no usuario
        userFiles.computeIfAbsent(user, k -> new ArrayList<>()).add(file);
        
        System.out.println("Arquivo registrado: " + file.fileName + " por " + user + " na sala " + room);
        return true;
    }
    
    // remover arquivo
    public boolean unregisterFile(String user, String fileName) {
        List<FileMetadata> files = userFiles.get(user);
        if(files == null) return false;
        
        // procurar arquivo
        FileMetadata toRemove = null;
        for(FileMetadata file : files) {
            if(file.fileName.equals(fileName)) {
                toRemove = file;
                break;
            }
        }
        
        if(toRemove != null) {
            // remover de todas as salas
            for(List<FileMetadata> roomFileList : roomFiles.values()) {
                roomFileList.removeIf(f -> f.fileName.equals(fileName) && f.ownerUser.equals(user));
            }
            
            // remover do usuario
            files.remove(toRemove);
            
            System.out.println("Arquivo removido: " + fileName + " de " + user);
            return true;
        }
        
        return false;
    }
    
    // listar arquivos da sala
    public List<FileMetadata> getFilesInRoom(String room) {
        List<FileMetadata> files = roomFiles.get(room);
        return files != null ? new ArrayList<>(files) : new ArrayList<>();
    }
    
    // listar arquivos do usuario
    public List<FileMetadata> getUserFiles(String user) {
        List<FileMetadata> files = userFiles.get(user);
        return files != null ? new ArrayList<>(files) : new ArrayList<>();
    }
    
    // procurar arquivo especifico
    public FileMetadata findFile(String room, String fileName) {
        List<FileMetadata> files = roomFiles.get(room);
        if(files != null) {
            for(FileMetadata file : files) {
                if(file.fileName.equals(fileName)) {
                    return file;
                }
            }
        }
        return null;
    }
    
    // remover todos arquivos de um usuario (quando desconecta)
    public void removeUserFiles(String user) {
        List<FileMetadata> files = userFiles.remove(user);
        if(files != null) {
            // remover de todas as salas
            for(List<FileMetadata> roomFileList : roomFiles.values()) {
                roomFileList.removeIf(f -> f.ownerUser.equals(user));
            }
            System.out.println("Removidos " + files.size() + " arquivos de " + user);
        }
    }
    
    // estatisticas
    public String getStats() {
        int totalFiles = userFiles.values().stream().mapToInt(List::size).sum();
        return "Arquivos registrados: " + totalFiles + " | Usuarios com arquivos: " + userFiles.size();
    }
}
