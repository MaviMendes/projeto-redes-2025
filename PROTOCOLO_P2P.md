# Protocolo P2P - Documentação Técnica

## 📡 Arquitetura de Comunicação

### Modelo Híbrido
- **Servidor Central (8080)**: Coordenação, descoberta de peers, metadados
- **Clientes P2P (9000-9999)**: Transferência direta de arquivos

## 🔄 Fluxo de Mensagens

### 1. Registro de Arquivo (REGISTER_FILE)
```json
Cliente → Servidor:
{
    "type": "REGISTER_FILE",
    "sender": "mavi",
    "payload": {
        "fileName": "teste.txt",
        "fileSize": 209,
        "md5Hash": "125f208dada8130e97b0c0456c40c155",
        "p2pPort": 9001,
        "ownerIP": "192.168.15.2"
    }
}

Servidor → Cliente:
{
    "type": "ACK",
    "payload": {
        "text": "Arquivo registrado: teste.txt"
    }
}
```

### 2. Listagem de Arquivos (LIST_FILES)
```json
Cliente → Servidor:
{
    "type": "LIST_FILES",
    "sender": "bob"
}

Servidor → Cliente:
{
    "type": "SERVER_INFO",
    "payload": {
        "files": [{
            "fileName": "teste.txt",
            "fileSize": 209,
            "md5Hash": "125f208dada8130e97b0c0456c40c155",
            "ownerUser": "mavi",
            "p2pPort": 9001,
            "host_ip": "192.168.15.2"
        }],
        "room": "sala1"
    }
}
```

### 3. Solicitação de Download (REQUEST_FILE)
```json
Cliente → Servidor:
{
    "type": "REQUEST_FILE",
    "sender": "bob",
    "payload": {
        "fileName": "teste.txt"
    }
}

Servidor → Cliente:
{
    "type": "FILE_TRANSFER_INFO",
    "payload": {
        "fileName": "teste.txt",
        "host": "192.168.15.2",
        "port": 9001,
        "fileSize": 209,
        "md5Hash": "125f208dada8130e97b0c0456c40c155"
    }
}
```

### 4. Transferência P2P Direta
```
Cliente B → Cliente A (192.168.15.2:9001):
"teste.txt\n"

Cliente A → Cliente B:
[8 bytes] fileSize (long)
[209 bytes] arquivo binário
```

## 🏗️ Componentes Implementados

### FileServer (Mini-servidor P2P)
- **Porta**: Dinâmica (9000-9999)
- **Protocolo**: TCP Socket
- **Threads**: Uma por conexão
- **Função**: Servir arquivos para outros clientes

### FileClient (Cliente P2P)
- **Conexão**: Socket direto para outros clientes
- **Timeout**: 5s para conexão
- **Progresso**: Feedback a cada 10%
- **Verificação**: MD5 automática

### TransferManager (Coordenador)
- **Upload**: Registra no servidor + inicia FileServer
- **Download**: Solicita info + conecta P2P
- **Validação**: Tamanho máximo 5MB
- **Integridade**: Hash MD5

## 🔐 Segurança e Validação

### Validações Implementadas
- **Tamanho**: Máximo 5MB por arquivo
- **Integridade**: Hash MD5 obrigatório
- **Conectividade**: Teste de conexão antes download
- **Timeout**: 30s para operações P2P

### Limitações de Segurança
- Sem criptografia (texto plano)
- Sem autenticação de arquivos
- Assume rede confiável
- Sem controle de acesso por arquivo

## 📊 Métricas e Monitoramento

### Logs Detalhados
```
[P2P] FileServer iniciado na porta 9001
[P2P] Arquivo disponibilizado: teste.txt
[P2P] Conectando a 192.168.15.2:9001
[P2P] Baixando teste.txt (209 bytes)
[P2P] Progresso: 100%
[P2P] Download concluido: teste.txt
Download verificado com sucesso! MD5 OK
```

### Debug do Servidor
```
DEBUG: Processando REGISTER_FILE
DEBUG: fileName=teste.txt
DEBUG: fileSizeObj=209 (tipo: class java.lang.Integer)
DEBUG: md5Hash=125f208dada8130e97b0c0456c40c155
DEBUG: Arquivo registrado com sucesso!
```

## 🚀 Performance

### Características
- **Concorrência**: Múltiplas transferências simultâneas
- **Eficiência**: Transferência direta sem proxy
- **Escalabilidade**: Sem gargalo no servidor central
- **Latência**: Mínima (conexão direta)

### Limitações
- **NAT/Firewall**: Requer portas abertas
- **Descoberta**: Depende do servidor central
- **Persistência**: Arquivos só disponíveis com cliente online

## 🔧 Configurações

### Portas
```java
public static final int SERVER_PORT = 8080;
public static final int P2P_PORT_START = 9000;
public static final int P2P_PORT_END = 9999;
public static final int TIMEOUT = 30000; // 30s
```

### Limites
```java
long maxSize = 5 * 1024 * 1024; // 5MB
int bufferSize = 4096; // 4KB buffer
```

## 🧪 Casos de Teste

### Cenários Cobertos
1. ✅ Upload e registro no servidor
2. ✅ Listagem de arquivos por sala
3. ✅ Download P2P com progresso
4. ✅ Verificação MD5 automática
5. ✅ Remoção de arquivos
6. ✅ Múltiplas salas isoladas
7. ✅ Desconexão e cleanup
8. ✅ Tratamento de erros

### Cenários de Erro
- Arquivo não encontrado
- Cliente offline
- Falha na conexão P2P
- MD5 não confere
- Arquivo muito grande
- Timeout de conexão

---

**Implementação**: 100% funcional conforme especificação
**Testes**: Todos os cenários validados
**Documentação**: Completa e atualizada
