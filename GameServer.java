package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GameServer {
    public static final int PORT = 1010;

    private static final List<ClientHandler> clients =
            Collections.synchronizedList(new ArrayList<>());

    private static final List<Player> connectedPlayers =
            Collections.synchronizedList(new ArrayList<>());

    private static final GameRoom waitingRoom = new GameRoom();
    private static final GameManager gameManager = new GameManager();

    public static void main(String[] args) {
        System.out.println("Color Game Server is running on port " + PORT);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("New client connected: " + socket.getInetAddress());

                ClientHandler handler = new ClientHandler(socket);
                clients.add(handler);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    public static synchronized boolean usernameExists(String username) {
        for (Player p : connectedPlayers) {
            if (p.getUsername().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    public static synchronized void addPlayer(Player player) {
        connectedPlayers.add(player);
    }

    public static synchronized void removePlayer(Player player) {
        connectedPlayers.remove(player);
        waitingRoom.removePlayer(player);
    }

    public static synchronized void removeClient(ClientHandler handler) {
        clients.remove(handler);
    }

    public static GameRoom getWaitingRoom() {
        return waitingRoom;
    }

    public static GameManager getGameManager() {
        return gameManager;
    }

    public static void broadcastToAll(String message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.send(message);
            }
        }
    }

    public static void broadcastConnectedList() {
        StringBuilder sb = new StringBuilder("CONNECTED_LIST|");
        synchronized (connectedPlayers) {
            for (int i = 0; i < connectedPlayers.size(); i++) {
                sb.append(connectedPlayers.get(i).getUsername());
                if (i < connectedPlayers.size() - 1) {
                    sb.append(",");
                }
            }
        }
        broadcastToAll(sb.toString());
    }

    public static void broadcastWaitingList() {
        StringBuilder sb = new StringBuilder("WAITING_LIST|");
        List<Player> waitingPlayers = waitingRoom.getWaitingPlayers();

        for (int i = 0; i < waitingPlayers.size(); i++) {
            sb.append(waitingPlayers.get(i).getUsername());
            if (i < waitingPlayers.size() - 1) {
                sb.append(",");
            }
        }

        broadcastToAll(sb.toString());
    }
}