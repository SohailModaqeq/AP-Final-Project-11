package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * The {@code ClientHandler} class represents a thread that handles communication between the server and a single client.
 * It listens for messages from the client, processes them, and broadcasts updates to other connected clients via the server.
 */
public class ClientHandler extends Thread {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private CanvasServer server;

    /**
     * Constructs a new {@code ClientHandler}.
     *
     * @param socket the {@code Socket} associated with the client connection.
     * @param server the {@code CanvasServer} managing this client.
     */
    public ClientHandler(Socket socket, CanvasServer server) {
        this.socket = socket;
        this.server = server;
    }

    /**
     * Sends a message to the connected client.
     *
     * @param msg the message to send.
     */
    public void send(String msg) {
        out.println(msg);
    }

    /**
     * The main logic of the client handler. This method initializes communication streams, handles incoming
     * client messages, and ensures the client's updates are synchronized across all connected clients.
     */
    @Override
    public void run() {
        try{
            System.out.println("Client connected.");
            // Initialize input and output streams
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            // Send the current canvas state to the newly connected client
            if (server.getCanvasManager().getCanvasState() != null){
                for (String line : server.getCanvasManager().getCurrentCanvasState()){
                    System.out.println("Sending initial state to new client: " + line);
                    send(line);
                }
            }

            String line;
            // The loop to listen to clients as long as the server is ruuning
            while ((line = in.readLine()) != null) {
                System.out.println("Received from client: " + line);
                server.getCanvasManager().processClientStep(line); // Update the canvas state
                server.broadcast(line);
            }
            System.out.println("client disconnected.");
            // Clean up and remove the client from the server's list
            server.removeCommunicator(this);
            out.close();
            in.close();
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
