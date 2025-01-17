package server;

import main.java.CanvasManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.ArrayList;

public class CanvasServer {
    private ServerSocket listen;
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
        try {
            while (true) {
                try {
                    // Accept incoming client connections
                    ClientHandler clientHandler = new ClientHandler(listen.accept(), this);
                    clientHandler.setDaemon(true);
                    clientHandler.start();
                    addCommunicator(clientHandler);
                }catch (IOException e) {
                    System.err.println("Error accepting client connection: " + e.getMessage());
                }
            }
        }finally {
            closeServer();
        }
    }

    public synchronized void addCommunicator(ClientHandler clientHandler) {
        clients.add(clientHandler);
        System.out.println("Client added. Total clients: " + clients.size());
    }

    public synchronized void removeCommunicator(ClientHandler clientHandler) {
        clients.remove(clientHandler);
        System.out.println("Client removed. Total clients: " + clients.size());
    }

    public synchronized void broadcast(String message) {
        System.out.println("Broadcasting message: " + message);
        for (ClientHandler client : clients) {
            client.send(message);
        }
    }

    private void closeServer() {
        try{
            if (listen != null && !listen.isClosed()) {
                listen.close();
                System.out.println("Server socket closed.");
            }
        }catch (IOException e) {
            System.err.println("Error closing server socket: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        ServerSocket serverSocket = null;
        try {
            serverSocket = new ServerSocket(8080);

            new CanvasServer(serverSocket).getConnections();
        } catch (IOException e) {
            System.err.println("Server failed to start: " + e.getMessage());
        } finally {
            if (serverSocket != null && !serverSocket.isClosed()) {
                try{
                    serverSocket.close();
                }catch (IOException e) {
                    System.err.println("Error closing server socket: " + e.getMessage());
                }
            }
        }
    }
}
