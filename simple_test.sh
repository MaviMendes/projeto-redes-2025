#!/bin/bash

echo "=== TESTE SIMPLES ==="

# compilar
./build.sh

# iniciar servidor
java -cp 'bin:bin/lib/*' server.ChatServer &
SERVER_PID=$!
echo "Servidor PID: $SERVER_PID"

sleep 2

# teste direto com socket
echo "Testando conexao direta..."
echo '{"type":"CONNECT","sender":"testBot","timestamp":1234567890,"payload":{}}' | nc localhost 8080

sleep 1

# parar servidor
kill $SERVER_PID
wait $SERVER_PID 2>/dev/null

echo "Teste concluido"
