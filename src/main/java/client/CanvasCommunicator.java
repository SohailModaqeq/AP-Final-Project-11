package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class CanvasCommunicator extends Thread {
    private PrintWriter out;
    private BufferedReader in;
    protected CanvasApp canvas;

    public CanvasCommunicator(String serverIP, int PORT, CanvasApp canvas) {
        System.out.println("Connecting to " + serverIP + "...");
        try {
            Socket socket = new Socket(serverIP, PORT);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            System.out.println("Connected to " + PORT + ".");
        }catch (IOException e) {
            System.err.println("Could not connect to server. Exiting...");
            e.printStackTrace();
            System.exit(-1);
        }
    }

    public void send(String message) {
        System.out.println("Sending to server: " + message);
        out.println(message);
    }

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
            System.out.println("Server connection closed.");
        }
    }
}
