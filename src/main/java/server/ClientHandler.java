package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler extends Thread {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private CanvasServer server;

    public ClientHandler(Socket socket, CanvasServer server) {
        this.socket = socket;
        this.server = server;
    }

    public void send(String msg) {
        out.println(msg);
    }

    @Override
    public void run() {
        try{
            System.out.println("Client connected.");
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            if (server.getCanvasManager().getCanvasState() != null){
                for (String line : server.getCanvasManager().getCurrentCanvasState()){
                    System.out.println("Sending initial state to new client: " + line);
                    send(line);
                }
            }

            String line;
            while ((line = in.readLine()) != null) {
                System.out.println("Received from client: " + line);
                server.getCanvasManager().processClientStep(line);
                server.broadcast(line);
            }
            System.out.println("client disconnected.");
            server.removeCommunicator(this);
            out.close();
            in.close();
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
