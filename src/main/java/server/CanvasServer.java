package server;

import main.java.CanvasManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.ArrayList;

public class CanvasServer {
    ServerSocket listen;
    private ArrayList<ClientHandler> clients;
    private CanvasManager canvasManager;

    public CanvasServer(ServerSocket listen) {
        this.listen = listen;
        canvasManager = new CanvasManager();
        clients = new ArrayList<>();
    }

    public CanvasManager getCanvasManager() {
        return canvasManager;
    }

    public void getConnections() throws IOException {
        System.out.println("Server ready for connections...");
        while(true) {
            ClientHandler clientHandler = new ClientHandler(listen.accept(), this);
            clientHandler.setDaemon(true);
            clientHandler.start();
            addCommunicator(clientHandler);
        }
    }

    public synchronized void addCommunicator(ClientHandler clientHandler) {
        clients.add(clientHandler);
    }

    public synchronized void removeCommunicator(ClientHandler clientHandler) {
        clients.remove(clientHandler);
    }

    public synchronized void broadcast(String message) {
        for (ClientHandler client : clients) {
            client.send(message);
        }
    }

    public static void main(String[] args) throws IOException {
        new CanvasServer(new ServerSocket(8080)).getConnections();
    }
}
