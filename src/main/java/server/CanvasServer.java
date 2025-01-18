package server;

import main.java.CanvasManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.ArrayList;

/**
 * The {@code CanvasServer} class represents the server side of the collaborative canvas.
 * It handles client connections, manages communication, and synchronizes the canvas state across all connected clients.
 */

public class CanvasServer {
    private ServerSocket listen;
    private ArrayList<ClientHandler> clients;
    private CanvasManager canvasManager;

    /**
     * Constructor
     *
     * @param listen the ServerSocket used to accept client connections.
     */
    public CanvasServer(ServerSocket listen) {
        this.listen = listen;
        canvasManager = new CanvasManager();
        clients = new ArrayList<>();
    }

    /**
     * Returns the {@code CanvasManager} instance used by the server.
     *
     * @return the {@code CanvasManager}.
     */
    public CanvasManager getCanvasManager() {
        return canvasManager;
    }

    /**
     * Continuously listens for and accepts client connections. Each connected client is handled by a
     * separate {@code ClientHandler} thread.
     *
     * @throws IOException if an I/O error occurs when accepting connections or interacting with the server socket.
     */
    public void getConnections() throws IOException {
        System.out.println("Server ready for connections...");
        try {
            while (true) {
                try {
                    // Accept incoming client connections and starts a new ClientHandler thread
                    ClientHandler clientHandler = new ClientHandler(listen.accept(), this);
                    clientHandler.setDaemon(true);
                    clientHandler.start();
                    addCommunicator(clientHandler);
                }catch (IOException e) {
                    System.err.println("Error accepting client connection: " + e.getMessage());
                }
            }
        }finally {
            closeServer(); // Close the server socket
        }
    }

    /**
     * Adds a new {@code ClientHandler} to the list of connected clients.
     *
     * @param clientHandler the {@code ClientHandler} to add.
     */
    public synchronized void addCommunicator(ClientHandler clientHandler) {
        clients.add(clientHandler);
        System.out.println("Client added. Total clients: " + clients.size());
    }

    /**
     * Removes a {@code ClientHandler} from the list of connected clients.
     *
     * @param clientHandler the {@code ClientHandler} to remove.
     */
    public synchronized void removeCommunicator(ClientHandler clientHandler) {
        clients.remove(clientHandler);
        System.out.println("Client removed. Total clients: " + clients.size());
    }

    /**
     * Broadcasts a message to all connected clients.
     *
     * @param message the message to broadcast.
     */
    public synchronized void broadcast(String message) {
        System.out.println("Broadcasting message: " + message);
        for (ClientHandler client : clients) {
            client.send(message);
        }
    }

    /**
     * Closes the server socket to stop accepting client connections.
     */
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

    /**
     * The entry point for the server application. Initializes the server and starts listening for connections.
     *
     * @param args command-line arguments (not used).
     */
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
