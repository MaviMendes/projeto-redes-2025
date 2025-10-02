#!/bin/bash

# script de teste automatizado completo
echo "=== TESTE AUTOMATIZADO CHAT P2P ==="

# criar diretorio de logs
mkdir -p logs
LOG_FILE="logs/test_$(date +%Y%m%d_%H%M%S).log"

echo "Logs salvos em: $LOG_FILE"
exec > >(tee -a "$LOG_FILE") 2>&1

echo "Iniciando teste em $(date)"

# compilar projeto
echo "=== COMPILANDO PROJETO ==="
./build.sh
if [ $? -ne 0 ]; then
    echo "ERRO: Falha na compilacao"
    exit 1
fi

# iniciar servidor em background
echo "=== INICIANDO SERVIDOR ==="
java -cp 'bin:bin/lib/*' server.ChatServer > logs/server.log 2>&1 &
SERVER_PID=$!
echo "Servidor iniciado com PID: $SERVER_PID"

# aguardar servidor iniciar
sleep 3

# testar se servidor esta rodando
if ! kill -0 $SERVER_PID 2>/dev/null; then
    echo "ERRO: Servidor nao iniciou corretamente"
    cat logs/server.log
    exit 1
fi

echo "✓ Servidor iniciado com sucesso"

# funcao para testar cliente
test_client() {
    local username=$1
    local commands=$2
    local output_file="logs/client_${username}.log"
    
    echo "=== TESTANDO CLIENTE: $username ==="
    
    # criar script de comandos
    echo -e "$username\n$commands" | java -cp 'bin:bin/lib/*' client.ChatClient > "$output_file" 2>&1 &
    local client_pid=$!
    
    # aguardar cliente processar
    sleep 2
    
    # verificar se cliente ainda esta rodando
    if kill -0 $client_pid 2>/dev/null; then
        # parar cliente
        kill $client_pid 2>/dev/null
        wait $client_pid 2>/dev/null
    fi
    
    echo "Cliente $username finalizado"
    echo "--- LOG DO CLIENTE $username ---"
    cat "$output_file"
    echo "--- FIM LOG $username ---"
}

# teste 1: cliente basico
test_client "testUser1" "/join general\noi pessoal!\n/users\n/quit"

sleep 1

# teste 2: segundo cliente
test_client "testUser2" "/join general\nola mundo!\n/users\n/files\n/quit"

sleep 1

# teste 3: mensagem privada
test_client "testUser3" "/join general\n/msg testUser1 oi privado\n/leave\n/quit"

sleep 2

# parar servidor
echo "=== PARANDO SERVIDOR ==="
kill $SERVER_PID 2>/dev/null
wait $SERVER_PID 2>/dev/null

echo "--- LOG DO SERVIDOR ---"
cat logs/server.log
echo "--- FIM LOG SERVIDOR ---"

# analise dos resultados
echo ""
echo "=== ANALISE DOS RESULTADOS ==="

# verificar se servidor iniciou
if grep -q "Servidor iniciado na porta 8080" logs/server.log; then
    echo "✓ Servidor iniciou corretamente"
else
    echo "✗ Servidor nao iniciou"
fi

# verificar conexoes
conexoes=$(grep -c "Nova conexao de" logs/server.log)
echo "✓ Conexoes detectadas: $conexoes"

# verificar mensagens CONNECT
connects=$(grep -c "DEBUG: Recebida mensagem tipo CONNECT" logs/server.log)
echo "✓ Mensagens CONNECT processadas: $connects"

# verificar joins
joins=$(grep -c "DEBUG: Recebida mensagem tipo JOIN_ROOM" logs/server.log)
echo "✓ Joins em salas: $joins"

# verificar mensagens de chat
chats=$(grep -c "DEBUG: Recebida mensagem tipo ROOM_MESSAGE" logs/server.log)
echo "✓ Mensagens de chat: $chats"

# verificar erros
erros=$(grep -c "ERRO\|Exception\|Error" logs/*.log)
if [ $erros -gt 0 ]; then
    echo "⚠ Erros encontrados: $erros"
    echo "Detalhes dos erros:"
    grep -n "ERRO\|Exception\|Error" logs/*.log
else
    echo "✓ Nenhum erro encontrado"
fi

# resumo final
echo ""
echo "=== RESUMO FINAL ==="
echo "Teste concluido em $(date)"
echo "Logs salvos em: logs/"
echo "Log principal: $LOG_FILE"

if [ $erros -eq 0 ] && [ $connects -gt 0 ] && [ $joins -gt 0 ]; then
    echo "🎉 TESTE PASSOU - Sistema funcionando!"
    exit 0
else
    echo "❌ TESTE FALHOU - Verificar logs"
    exit 1
fi
