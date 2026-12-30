package server;

import java.util.ArrayList;
import java.util.List;

public class GameRoom {
    private final List<Player> waitingPlayers;
    private final int maxPlayersForGame;

    public GameRoom() {
        waitingPlayers = new ArrayList<>();
        maxPlayersForGame = 4;
    }

    public synchronized void addPlayer(Player player) {
        if (player != null && !waitingPlayers.contains(player) && waitingPlayers.size() < maxPlayersForGame) {
            waitingPlayers.add(player);
            player.setStatus("WAITING");
        }
    }

    public synchronized void removePlayer(Player player) {
        waitingPlayers.remove(player);
        if (player != null) {
            player.setStatus("CONNECTED");
        }
    }

    public synchronized boolean contains(Player player) {
        return waitingPlayers.contains(player);
    }

    public synchronized List<Player> getWaitingPlayers() {
        return new ArrayList<>(waitingPlayers);
    }

    public int getMaxPlayersForGame() {
        return maxPlayersForGame;
    }

    public synchronized boolean isFull() {
        return waitingPlayers.size() >= maxPlayersForGame;
    }

    public synchronized int size() {
        return waitingPlayers.size();
    }

    public synchronized void clear() {
        waitingPlayers.clear();
    }
}