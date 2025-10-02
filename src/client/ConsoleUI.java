package client;

import java.util.Scanner;

// classe pra melhorar a interface do console
public class ConsoleUI {
    
    private Scanner scanner;
    
    public ConsoleUI() {
        scanner = new Scanner(System.in);
    }
    
    // mostrar banner inicial
    public void showBanner() {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║          CHAT P2P CLIENT            ║");
        System.out.println("║     Projeto de Redes 2025 v2        ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println();
    }
    
    // pedir input do usuario
    public String getUserInput(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
    
    // mostrar mensagem com formatacao
    public void showMessage(String type, String message) {
        switch(type.toUpperCase()) {
            case "INFO":
                System.out.println("ℹ " + message);
                break;
            case "ERROR":
                System.out.println("✗ ERRO: " + message);
                break;
            case "SUCCESS":
                System.out.println("✓ " + message);
                break;
            case "CHAT":
                System.out.println("💬 " + message);
                break;
            default:
                System.out.println(message);
        }
    }
    
    // mostrar status da conexao
    public void showConnectionStatus(String server, boolean connected) {
        if(connected) {
            System.out.println("🟢 Conectado ao servidor: " + server);
        } else {
            System.out.println("🔴 Desconectado do servidor");
        }
    }
    
    // mostrar info da sala atual
    public void showRoomInfo(String room, int userCount) {
        if(room != null) {
            System.out.println("📍 Sala atual: " + room + " (" + userCount + " usuarios)");
        } else {
            System.out.println("📍 Nao esta em nenhuma sala");
        }
    }
    
    // limpar tela (meio gambiarra mas funciona)
    public void clearScreen() {
        for(int i = 0; i < 50; i++) {
            System.out.println();
        }
    }
    
    // mostrar prompt customizado
    public void showPrompt(String username, String room) {
        if(room != null) {
            System.out.print("[" + room + "] " + username + "> ");
        } else {
            System.out.print(username + "> ");
        }
    }
    
    // mostrar lista formatada
    public void showList(String title, java.util.List<String> items) {
        System.out.println("\n=== " + title + " ===");
        if(items.isEmpty()) {
            System.out.println("(vazio)");
        } else {
            for(int i = 0; i < items.size(); i++) {
                System.out.println((i + 1) + ". " + items.get(i));
            }
        }
        System.out.println();
    }
    
    // confirmar acao
    public boolean confirm(String message) {
        System.out.print(message + " (s/n): ");
        String response = scanner.nextLine().trim().toLowerCase();
        return response.equals("s") || response.equals("sim") || response.equals("y") || response.equals("yes");
    }
    
    public void close() {
        if(scanner != null) {
            scanner.close();
        }
    }
}
