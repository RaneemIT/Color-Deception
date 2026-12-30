package server;

public class Player {
    private String username;
    private String status; // CONNECTED / WAITING / PLAYING
    private ClientHandler handler;
    private int score;
    private boolean inCurrentGame;

    public Player(String username, ClientHandler handler) {
        this.username = username;
        this.handler = handler;
        this.status = "CONNECTED";
        this.score = 0;
        this.inCurrentGame = false;
    }

    public String getUsername() {
        return username;
    }

    public String getStatus() {
        return status;
    }

    public ClientHandler getHandler() {
        return handler;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public boolean isInCurrentGame() {
        return inCurrentGame;
    }

    public void setInCurrentGame(boolean inCurrentGame) {
        this.inCurrentGame = inCurrentGame;
    }
}