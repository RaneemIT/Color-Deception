package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Player player;

    public ClientHandler(Socket socket) throws IOException {
        this.socket = socket;
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);
    }

    public void send(String message) {
        out.println(message);
    }

    @Override
    public void run() {
        try {
            String message;

            while ((message = in.readLine()) != null) {
                message = message.trim();

                if (message.isEmpty()) {
                    continue;
                }

                if (isNumeric(message)) {
                    GameServer.getGameManager().handleNumericAnswer(player, message);
                    continue;
                }

                String[] parts = message.split("\\|", 2);
                String command = parts[0];

                switch (command) {
                    case "CONNECT":
                        handleConnect(parts);
                        break;

                    case "PLAY_REQUEST":
                        handlePlayRequest();
                        break;

                    case "LEAVE":
                        handleLeave();
                        break;

                    default:
                        send("ERROR|Unknown command");
                        break;
                }
            }

        } catch (IOException e) {
            System.out.println("Client disconnected");
        } finally {
            cleanup();
        }
    }

    private boolean isNumeric(String text) {
        try {
            Integer.parseInt(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void handleConnect(String[] parts) {
        if (parts.length < 2) {
            send("ERROR|Username required");
            return;
        }

        String username = parts[1].trim();

        if (username.isEmpty()) {
            send("ERROR|Username required");
            return;
        }

        if (GameServer.usernameExists(username)) {
            send("ERROR|Username already exists");
            return;
        }

        player = new Player(username, this);

        GameServer.addPlayer(player);

        send("CONNECTED|Welcome " + username);
        GameServer.broadcastToAll("NOTIFY|" + username + " joined the server");
        GameServer.broadcastConnectedList();
        GameServer.broadcastWaitingList();
    }

    private void handlePlayRequest() {
        if (player == null) {
            send("ERROR|Connect first");
            return;
        }

        if (player.isInCurrentGame()) {
            send("ERROR|You are already in a game");
            return;
        }

        GameRoom room = GameServer.getWaitingRoom();

        if (room.contains(player)) {
            send("ERROR|You are already in waiting room");
            return;
        }

        if (room.isFull()) {
            send("NOTIFY|Waiting room is full. Please wait until the game finishes.");
            return;
        }

        room.addPlayer(player);

        send("QUEUED|You joined the waiting room");
        GameServer.broadcastToAll("NOTIFY|" + player.getUsername() + " joined the waiting room");
        GameServer.broadcastWaitingList();

        GameServer.getGameManager().onWaitingRoomUpdated();
    }

    private void handleLeave() {
        if (player == null) {
            send("ERROR|Connect first");
            return;
        }

        GameServer.getGameManager().handleLeaveRequest(player);
        GameServer.broadcastWaitingList();
    }

    private void cleanup() {
        try {
            if (player != null) {
                GameServer.getGameManager().handleDisconnect(player);
            }

            GameServer.removeClient(this);

            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null) socket.close();

        } catch (IOException e) {
            System.out.println("Cleanup error");
        }
    }
}