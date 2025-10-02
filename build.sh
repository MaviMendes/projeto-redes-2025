#!/bin/bash

# script de build simples
echo "=== BUILD CHAT P2P ==="

# compilar com maven
echo "Compilando projeto..."
mvn clean compile

if [ $? -eq 0 ]; then
    echo "✓ Compilacao OK"
    
    # criar diretorio de executaveis
    mkdir -p bin/lib
    
    # copiar classes compiladas
    cp -r target/classes/* bin/
    
    # copiar dependencias
    mvn dependency:copy-dependencies -DoutputDirectory=bin/lib
    
    echo "✓ Build concluido!"
    echo ""
    echo "Para executar:"
    echo "  Servidor: java -cp 'bin:bin/lib/*' server.ChatServer"
    echo "  Cliente:  java -cp 'bin:bin/lib/*' client.ChatClient"
    echo "  Teste:    java -cp 'bin:bin/lib/*' tests.ClientServerTest"
    
else
    echo "✗ Erro na compilacao"
    exit 1
fi
