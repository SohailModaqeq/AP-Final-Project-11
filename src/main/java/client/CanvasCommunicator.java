package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Handles communication between the client and the server for the collaborative canvas application.
 * This class manages sending and receiving messages and acts as a bridge between the client-side application
 * and the server.
 */
public class CanvasCommunicator extends Thread {
    private PrintWriter out;
    private BufferedReader in;
    protected CanvasApp canvas;
    private Socket socket;

    /**
     * Constructs a {@code CanvasCommunicator} object and initializes the connection to the server.
     *
     * @param serverIP the IP address of the server.
     * @param PORT     the port number to connect to the server.
     * @param canvas   the instance of the client-side application for processing server messages.
     */
    public CanvasCommunicator(String serverIP, int PORT, CanvasApp canvas) {
        this.canvas = canvas;
        System.out.println("Connecting to " + serverIP + ":" + PORT +"...");
        try {
            this.socket = new Socket(serverIP, PORT);
            this.out = new PrintWriter(socket.getOutputStream(), true);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            System.out.println("Connected to server at " + serverIP + ":" + PORT + ".");
        }catch (IOException e) {
            System.err.println("Could not connect to server. Exiting...");
            e.printStackTrace();
            System.exit(-1);
        }
    }

    /**
     * Sends a message to the server.
     *
     * @param message the message to send to the server.
     */
    public void send(String message) {
        if (out != null) {
            System.out.println("Sending to server: " + message);
            out.println(message);
            out.flush();
        } else {
            System.err.println("Output stream is not initialized. Message not sent: " + message);
        }
    }

    /**
     * The main run method for the thread. Continuously listens for messages from the server
     * and passes them to the client application for processing.
     */
    @Override
    public void run() {
        try{
            String message;
            while((message = in.readLine()) != null) {
                System.out.println("Received from server: " + message);
                canvas.processServerMessage(message);
            }
        }catch (IOException e) {
            System.err.println("Error in communication with the server.");
            e.printStackTrace();
        } finally {
            closeResources();
        }
    }

    /**
     * Closes all resources including input/output streams and the socket connection.
     */
    private void closeResources() {
        try {
            if (in != null) {
                in.close();
            }
            if (out != null) {
                out.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            System.out.println("Server connection closed.");
        } catch (IOException e) {
            System.err.println("Error while closing resources.");
            e.printStackTrace();
        }
    }
}
