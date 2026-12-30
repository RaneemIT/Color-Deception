package client;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;

public class GameClient {
    private final Socket socket;
    private final PrintWriter out;

    public GameClient(String host, int port, GameGUI gui) throws IOException {
        socket = new Socket(host, port);
        out = new PrintWriter(socket.getOutputStream(), true);

        ServerListener listener = new ServerListener(socket, gui);
        new Thread(listener).start();
    }

    public void send(String message) {
        out.println(message);
    }
}