# Chat Distribuído com Compartilhamento P2P de Arquivos

Sistema híbrido que combina chat em salas com transferência direta de arquivos entre usuários, demonstrando comunicação de redes e protocolos TCP/IP.

## Arquitetura

```
┌─────────────────────────────────────────────────────────┐
│                   SERVIDOR CENTRAL                      │
│  - Gerenciamento de salas e usuários                    │
│  - Roteamento de mensagens                              │
│  - Coordenação de transferências P2P                    │
│  - Armazenamento de metadados de arquivos               │
└─────────────────────────────────────────────────────────┘
                            │
        ┌───────────────────┼───────────────────┐
        │                   │                   │
    CLIENT A            CLIENT B            CLIENT C
    - Chat              - Chat              - Chat
    - FileServer P2P    - FileServer P2P    - FileServer P2P
    - FileClient P2P    - FileClient P2P    - FileClient P2P
    
    [Conexão P2P direta para transferência de arquivos]
```

## Funcionalidades

### Sistema de Chat
-  Criar/entrar em salas temáticas
-  Enviar mensagens públicas na sala
-  Mensagens privadas entre usuários
-  Listar usuários online na sala
-  Histórico de mensagens da sessão

### Compartilhamento P2P de Arquivos
-  Upload de arquivo para disponibilização (máx 5MB)
-  Lista de arquivos disponíveis na sala
-  Download P2P direto entre clientes
-  Progresso de transferência em tempo real
-  Verificação de integridade via hash MD5
-  Descoberta automática de IP/porta
-  FileServer dinâmico (porta 9000-9999)

##  Como Executar

### Compilar
```bash
./build.sh
```

### Executar Servidor
```bash
java -cp 'target/classes:bin/lib/*' server.ChatServer
```

### Executar Cliente
```bash
java -cp 'target/classes:bin/lib/*' client.ChatClient
```

### Teste Automatizado
```bash
./test_p2p.sh
```

## 📋 Comandos Disponíveis

### Chat Básico
```bash
/join <sala>        - Entrar em sala
/leave              - Sair da sala atual
/users              - Listar usuários online
/msg <user> <texto> - Mensagem privada
/help               - Mostrar ajuda
/quit               - Sair do chat
```

### Sistema P2P
```bash
/upload <arquivo>   - Compartilhar arquivo (max 5MB)
/download <arquivo> - Baixar arquivo P2P
/remove <arquivo>   - Remover arquivo compartilhado
/files              - Listar arquivos disponíveis
```

##  Componentes Técnicos

### Estrutura do Projeto
```
src/
├── server/
│   ├── ChatServer.java            Servidor principal
│   ├── ClientHandler.java         Thread para cada cliente
│   ├── Room.java                  Gerenciamento de salas
│   └── FileRegistry.java          Registro de arquivos P2P
│
├── client/
│   ├── ChatClient.java            Cliente principal
│   ├── MessageHandler.java        Processamento de mensagens
│   ├── FileServer.java            Mini-servidor P2P
│   ├── FileClient.java            Cliente P2P para downloads
│   ├── TransferManager.java       Gerenciador de transferências
│   ├── ConnectionManager.java     Gerenciamento de conexão
│   └── ConsoleUI.java             Interface de usuário
│
├── protocol/
│   ├── Message.java               Classe base de mensagem
│   ├── MessageType.java           Enum com tipos de mensagem
│   ├── FileMetadata.java          Informações sobre arquivos
│   ├── FileUtils.java             Utilitários para arquivos
│   └── NetworkUtils.java          Utilitários de rede
│
└── utils/
    └── JSONUtils.java             Serialização JSON
```

## 📡 Protocolo de Comunicação

### Portas
- **Servidor Central**: 8080 (fixo)
- **P2P FileServers**: 9000-9999 (dinâmico)

### Tipos de Mensagens
```java
public enum MessageType {
    // Controle de Conexão
    CONNECT, DISCONNECT, HEARTBEAT,
    
    // Chat
    JOIN_ROOM, LEAVE_ROOM, ROOM_MESSAGE, 
    PRIVATE_MESSAGE, LIST_USERS,
    
    // Arquivos P2P
    REGISTER_FILE, UNREGISTER_FILE, LIST_FILES,
    REQUEST_FILE, FILE_TRANSFER_INFO,
    
    // Respostas
    ACK, ERROR, SERVER_INFO
}
```

### Formato das Mensagens (JSON)
```json
{
    "type": "ROOM_MESSAGE",
    "sender": "user123",
    "room": "general",
    "timestamp": 1234567890,
    "payload": {
        "text": "Olá pessoal!"
    }
}
```

##  Fluxo P2P Completo

### 1. Upload de Arquivo
```
Cliente A → REGISTER_FILE → Servidor Central
Servidor Central → ACK → Cliente A
FileServer iniciado na porta 9001
```

### 2. Listagem de Arquivos
```
Cliente B → LIST_FILES → Servidor Central
Servidor Central → SERVER_INFO {files: [...]} → Cliente B
```

### 3. Download P2P
```
Cliente B → REQUEST_FILE → Servidor Central
Servidor Central → FILE_TRANSFER_INFO {host, port} → Cliente B
Cliente B → [Conexão P2P direta] → Cliente A:9001
Cliente A → [Envia arquivo] → Cliente B
Verificação MD5 automática
```

##  Exemplo de Teste

### Terminal 1 - Servidor
```bash
java -cp 'target/classes:bin/lib/*' server.ChatServer
```

### Terminal 2 - Cliente 1
```bash
java -cp 'target/classes:bin/lib/*' client.ChatClient
# Digite: mavi
/join sala1
/upload teste-p2p.txt
/files
```

### Terminal 3 - Cliente 2
```bash
java -cp 'target/classes:bin/lib/*' client.ChatClient
# Digite: bob
/join sala1
/files
/download teste-p2p.txt
```

### Resultado Esperado
```
[P2P] FileServer iniciado na porta 9001
[P2P] Arquivo disponibilizado: teste-p2p.txt
[P2P] Conectando a 192.168.15.2:9001
[P2P] Baixando teste-p2p.txt (209 bytes)
[P2P] Progresso: 100%
[P2P] Download concluido: teste-p2p.txt
Download verificado com sucesso! MD5 OK
```

##  Logs e Monitoramento

### Logs do Servidor
```
logs/servidor-YYYY-MM-DD_HH-MM-SS.log
```

### Logs dos Clientes
```
logs/client_<username>.log
```

### Formato de Log
```
[2025-10-01 18:14:01.123] [INFO] [SERVER] Cliente mavi conectado de 192.168.15.2:54321
[2025-10-01 18:14:02.456] [CHAT] [ROOM:sala1] mavi: Olá pessoal!
[2025-10-01 18:14:03.789] [P2P] [REGISTER] mavi registrou teste-p2p.txt (209B, MD5: 125f208...)
[2025-10-01 18:14:04.012] [P2P] [TRANSFER] bob → mavi: teste-p2p.txt INICIADO
[2025-10-01 18:14:05.234] [P2P] [TRANSFER] bob → mavi: teste-p2p.txt CONCLUÍDO (MD5: OK)
```

##  Limitações e Especificações

- **Tamanho de arquivo**: Máximo 5MB
- **Transferência**: Arquivo completo em uma conexão
- **Segurança**: Validação de tamanho e hash MD5
- **Rede**: Assume conectividade direta entre clientes
- **Persistência**: Dados em memória (não persistem após reinicialização)
- **Concorrência**: Suporte a múltiplos clientes simultâneos
- **Timeout**: 30s para conexões P2P

##  Demonstração de Conceitos de Redes

### Protocolos Utilizados
- **TCP/IP**: Comunicação confiável cliente-servidor e P2P
- **JSON**: Serialização de mensagens estruturadas
- **Socket Programming**: Implementação de cliente/servidor
- **Multi-threading**: Gerenciamento de múltiplas conexões
- **P2P Networking**: Transferência direta entre clientes

### Arquiteturas Demonstradas
- **Cliente-Servidor**: Chat centralizado
- **Peer-to-Peer**: Transferência de arquivos
- **Híbrida**: Coordenação central + comunicação direta
- **Descoberta de Serviços**: Localização de peers via servidor central

## 👥 Equipe

Projeto desenvolvido para a disciplina de Redes de Computadores 2025.

---

**Status**:  **IMPLEMENTAÇÃO COMPLETA**
- Sistema de chat funcional
- Transferências P2P implementadas
- Verificação de integridade
- Logs detalhados
- Testes automatizados
