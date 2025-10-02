package protocol;

// informacoes sobre arquivos compartilhados
public class FileMetadata {
    public String fileName;
    public long fileSize;
    public String md5Hash;
    public String ownerUser;
    public int p2pPort;
    public String host_ip; 
    
    public FileMetadata() {}
    
    public FileMetadata(String fileName, long fileSize, String md5Hash) {
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.md5Hash = md5Hash;
    }
    
    // metodo pra verificar se arquivo eh valido
    public boolean isValid() {
        return fileName != null && !fileName.isEmpty() && 
               fileSize > 0 && fileSize <= 5 * 1024 * 1024 && // max 5MB
               md5Hash != null && md5Hash.length() == 32;
    }
    
    // converter tamanho pra string legivel
    public String getSizeString() {
        if(fileSize < 1024) return fileSize + " B";
        if(fileSize < 1024 * 1024) return (fileSize / 1024) + " KB";
        return (fileSize / (1024 * 1024)) + " MB";
    }
    
    // getters e setters
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    
    public String getMd5Hash() { return md5Hash; }
    public void setMd5Hash(String md5Hash) { this.md5Hash = md5Hash; }
    
    public String getOwner() { return ownerUser; }
    public void setOwner(String owner) { this.ownerUser = owner; }
    
    public int getP2pPort() { return p2pPort; }
    public void setP2pPort(int port) { this.p2pPort = port; }
    
    public String getOwnerIP() { return host_ip; }
    public void setOwnerIP(String ip) { this.host_ip = ip; }
    
    @Override
    public String toString() {
        return fileName + " (" + getSizeString() + ")";
    }
}
