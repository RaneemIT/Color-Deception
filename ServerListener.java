package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;

public class ServerListener implements Runnable {
    private final Socket socket;
    private final BufferedReader in;
    private final GameGUI gui;

    public ServerListener(Socket socket, GameGUI gui) throws IOException {
        this.socket = socket;
        this.gui = gui;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
    }

    @Override
    public void run() {
        try {
            String message;
            while ((message = in.readLine()) != null) {
                gui.handleServerMessage(message);
            }
        } catch (IOException e) {
            gui.showNotification("Disconnected from server");
        } finally {
            try {
                in.close();
                socket.close();
            } catch (IOException e) {
                gui.showNotification("Connection closed");
            }
        }
    }
}