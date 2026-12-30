package server;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GameManager {
    private final List<Question> questions;
    private final List<Player> currentPlayers;

    private boolean gameRunning;
    private boolean roundOpen;
    private boolean waitingTimerRunning;

    private int currentRoundIndex;
    private int roundToken;

    private Question currentQuestion;
    private final Set<String> answeredPlayers;

    public GameManager() {
        questions = new ArrayList<>();
        currentPlayers = new ArrayList<>();
        answeredPlayers = new HashSet<>();

        gameRunning = false;
        roundOpen = false;
        waitingTimerRunning = false;
        currentRoundIndex = -1;
        roundToken = 0;

        loadQuestions();
    }

    private void loadQuestions() {
        questions.add(new Question(
                1,
                "round1.jpeg",
                "What is the color of the text?",
                List.of("Blue", "Red", "Green", "Yellow"),
                Set.of(1),
                "Blue"
        ));

        questions.add(new Question(
                2,
                "round2.jpeg",
                "What is the color of this object? (Answer incorrectly)",
                List.of("Yellow", "Blue", "Red", "Green"),
                Set.of(2, 3, 4),
                "Any color except Yellow"
        ));

        questions.add(new Question(
                3,
                "round3.jpeg",
                "What is the color of the small object?",
                List.of("Pink", "Green", "Blue", "Red"),
                Set.of(1),
                "Pink"
        ));

        questions.add(new Question(
                4,
                "round4.jpeg",
                "Which color is NOT present in the image?",
                List.of("Green", "Blue", "Orange", "Red"),
                Set.of(4),
                "Red"
        ));

        questions.add(new Question(
                5,
                "round5.jpeg",
                "What was the color of the carpet in the previous round?",
                List.of("Orange", "Brown", "Blue", "Green"),
                Set.of(1),
                "Orange"
        ));
    }

    public synchronized boolean isGameRunning() {
        return gameRunning;
    }

    public synchronized void onWaitingRoomUpdated() {
        if (gameRunning) {
            return;
        }

        GameRoom room = GameServer.getWaitingRoom();

        if (room.isFull()) {
            startGameFromWaitingRoom();
            return;
        }

        if (room.size() > 1 && !waitingTimerRunning) {
            startWaitingTimer();
        }
    }

    private void startWaitingTimer() {
        waitingTimerRunning = true;

        new Thread(() -> {
            try {
                Thread.sleep(10000);
            } catch (InterruptedException ignored) {
            }

            synchronized (GameManager.this) {
                waitingTimerRunning = false;

                if (!gameRunning && GameServer.getWaitingRoom().size() > 1) {
                    startGameFromWaitingRoom();
                }
            }
        }).start();
    }

    private void startGameFromWaitingRoom() {
        List<Player> playersToStart = GameServer.getWaitingRoom().getWaitingPlayers();

        if (playersToStart.isEmpty()) {
            return;
        }

        currentPlayers.clear();

        for (Player player : playersToStart) {
            GameServer.getWaitingRoom().removePlayer(player);
            player.setStatus("PLAYING");
            player.setInCurrentGame(true);
            player.setScore(0);
            currentPlayers.add(player);
        }

        GameServer.broadcastWaitingList();

        gameRunning = true;
        roundOpen = false;
        waitingTimerRunning = false;
        currentRoundIndex = -1;
        currentQuestion = null;
        answeredPlayers.clear();
        roundToken++;

        broadcastToCurrentPlayers("GAME_STARTED|Game started with: " + getCurrentPlayersNames());
        broadcastScores();

        startNextRound();
    }

    private String getCurrentPlayersNames() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < currentPlayers.size(); i++) {
            sb.append(currentPlayers.get(i).getUsername());
            if (i < currentPlayers.size() - 1) {
                sb.append(", ");
            }
        }
        return sb.toString();
    }

    private synchronized void startNextRound() {
        currentRoundIndex++;

        if (currentRoundIndex >= questions.size()) {
            endGame();
            return;
        }

        currentQuestion = questions.get(currentRoundIndex);
        answeredPlayers.clear();
        roundOpen = true;
        roundToken++;

        int token = roundToken;

        broadcastToCurrentPlayers(
                "QUESTION|" +
                currentQuestion.getRoundNumber() + "|" +
                currentQuestion.getImageName() + "|" +
                currentQuestion.getQuestionText() + "|" +
                currentQuestion.getOptionsText()
        );

        startRoundTimer(token, 25);
    }

    private void startRoundTimer(int token, int seconds) {
        new Thread(() -> {
            try {
                for (int i = seconds; i >= 1; i--) {
                    synchronized (GameManager.this) {
                        if (!gameRunning || token != roundToken) {
                            return;
                        }
                        broadcastToCurrentPlayers("ROUND_TIME|" + i);
                    }
                    Thread.sleep(1000);
                }

                synchronized (GameManager.this) {
                    if (!gameRunning || token != roundToken) {
                        return;
                    }

                    if (roundOpen) {
                        roundOpen = false;
                        roundToken++;

                        broadcastToCurrentPlayers(
                                "ROUND_RESULT|No Winner|Correct answer: " + currentQuestion.getCorrectAnswerText()
                        );
                        broadcastScores();
                        scheduleNextRound();
                    }
                }
            } catch (InterruptedException ignored) {
            }
        }).start();
    }

    private void scheduleNextRound() {
        int tokenSnapshot = roundToken;

        new Thread(() -> {
            try {
                Thread.sleep(6000);
            } catch (InterruptedException ignored) {
            }

            synchronized (GameManager.this) {
                if (!gameRunning || tokenSnapshot != roundToken) {
                    return;
                }
                startNextRound();
            }
        }).start();
    }

    public synchronized void handleNumericAnswer(Player player, String text) {
        if (player == null || !gameRunning || !roundOpen || currentQuestion == null) {
            return;
        }

        if (!currentPlayers.contains(player) || !player.isInCurrentGame()) {
            return;
        }

        if (answeredPlayers.contains(player.getUsername())) {
            player.getHandler().send("ERROR|You already answered this round");
            return;
        }

        int selectedOption;
        try {
            selectedOption = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            player.getHandler().send("ERROR|Please enter a valid option number");
            return;
        }

        if (selectedOption < 1 || selectedOption > currentQuestion.getOptions().size()) {
            player.getHandler().send("ERROR|Option number out of range");
            return;
        }

        answeredPlayers.add(player.getUsername());

        if (currentQuestion.isCorrect(selectedOption)) {
            roundOpen = false;
            roundToken++;

            player.setScore(player.getScore() + 1);

            broadcastToCurrentPlayers(
                    "ROUND_RESULT|Winner: " + player.getUsername() +
                    "|Correct answer: " + currentQuestion.getCorrectAnswerText()
            );
            broadcastScores();
            scheduleNextRound();
        } else {
            player.getHandler().send("NOTIFY|Wrong answer");

            if (answeredPlayers.size() >= currentPlayers.size()) {
                roundOpen = false;
                roundToken++;

                broadcastToCurrentPlayers(
                        "ROUND_RESULT|No Winner|Correct answer: " + currentQuestion.getCorrectAnswerText()
                );
                broadcastScores();
                scheduleNextRound();
            }
        }
    }

    private synchronized void endGame() {
        roundOpen = false;
        gameRunning = false;
        waitingTimerRunning = false;
        currentQuestion = null;
        currentRoundIndex = -1;
        roundToken++;
        answeredPlayers.clear();

        String endMessage = buildWinnerMessage();

        broadcastScores();
        broadcastToCurrentPlayers("GAME_ENDED|" + endMessage);

        for (Player player : currentPlayers) {
            player.setInCurrentGame(false);
            player.setStatus("CONNECTED");
        }

        currentPlayers.clear();

        if (GameServer.getWaitingRoom().size() > 1) {
            onWaitingRoomUpdated();
        }
    }

    private String buildWinnerMessage() {
        if (currentPlayers.isEmpty()) {
            return "No winner";
        }

        int maxScore = -1;
        List<Player> winners = new ArrayList<>();

        for (Player player : currentPlayers) {
            if (player.getScore() > maxScore) {
                maxScore = player.getScore();
                winners.clear();
                winners.add(player);
            } else if (player.getScore() == maxScore) {
                winners.add(player);
            }
        }

        if (maxScore <= 0) {
            return "No winner";
        }

        if (winners.size() == 1) {
            return "Winner: " + winners.get(0).getUsername();
        }

        StringBuilder sb = new StringBuilder("Tie: ");
        for (int i = 0; i < winners.size(); i++) {
            sb.append(winners.get(i).getUsername());
            if (i < winners.size() - 1) {
                sb.append(", ");
            }
        }
        return sb.toString();
    }

    public synchronized void handleLeaveRequest(Player player) {
        if (player == null) {
            return;
        }

        if (currentPlayers.contains(player)) {
            currentPlayers.remove(player);
            answeredPlayers.remove(player.getUsername());

            player.setInCurrentGame(false);
            player.setStatus("CONNECTED");

            player.getHandler().send("LEFT_GAME|You left the current game");
            broadcastToCurrentPlayers("PLAYER_LEFT_GAME|" + player.getUsername() + " left the current game");
            broadcastScores();

            if (currentPlayers.size() == 1) {
                Player lastPlayer = currentPlayers.get(0);
                broadcastToCurrentPlayers("GAME_ENDED|Winner: " + lastPlayer.getUsername() + " (last remaining player)");
                lastPlayer.setInCurrentGame(false);
                lastPlayer.setStatus("CONNECTED");

                currentPlayers.clear();
                gameRunning = false;
                roundOpen = false;
                waitingTimerRunning = false;
                currentQuestion = null;
                currentRoundIndex = -1;
                roundToken++;
                answeredPlayers.clear();

                if (GameServer.getWaitingRoom().size() > 1) {
                    onWaitingRoomUpdated();
                }
            } else if (currentPlayers.isEmpty()) {
                gameRunning = false;
                roundOpen = false;
                waitingTimerRunning = false;
                currentQuestion = null;
                currentRoundIndex = -1;
                roundToken++;
                answeredPlayers.clear();
            }

            return;
        }

        if (GameServer.getWaitingRoom().contains(player)) {
            GameServer.getWaitingRoom().removePlayer(player);
            player.getHandler().send("LEFT_WAITING|You left the waiting room");

            GameServer.broadcastToAll("NOTIFY|" + player.getUsername() + " left the waiting room");
            GameServer.broadcastWaitingList();

            if (!gameRunning && GameServer.getWaitingRoom().size() > 1) {
                onWaitingRoomUpdated();
            }

            return;
        }

        player.getHandler().send("ERROR|You are not in waiting room or game");
    }

    public synchronized void handleDisconnect(Player player) {
        if (player == null) {
            return;
        }

        boolean wasPlaying = currentPlayers.contains(player);
        boolean wasWaiting = GameServer.getWaitingRoom().contains(player);

        if (wasPlaying) {
            currentPlayers.remove(player);
            answeredPlayers.remove(player.getUsername());

            player.setInCurrentGame(false);
            player.setStatus("CONNECTED");

            broadcastToCurrentPlayers("PLAYER_LEFT_GAME|" + player.getUsername() + " disconnected");
            broadcastScores();

            if (currentPlayers.size() == 1) {
                Player lastPlayer = currentPlayers.get(0);
                broadcastToCurrentPlayers("GAME_ENDED|Winner: " + lastPlayer.getUsername() + " (last remaining player)");
                lastPlayer.setInCurrentGame(false);
                lastPlayer.setStatus("CONNECTED");

                currentPlayers.clear();
                gameRunning = false;
                roundOpen = false;
                waitingTimerRunning = false;
                currentQuestion = null;
                currentRoundIndex = -1;
                roundToken++;
                answeredPlayers.clear();
            } else if (currentPlayers.isEmpty()) {
                gameRunning = false;
                roundOpen = false;
                waitingTimerRunning = false;
                currentQuestion = null;
                currentRoundIndex = -1;
                roundToken++;
                answeredPlayers.clear();
            }
        }

        GameServer.removePlayer(player);

        GameServer.broadcastToAll("NOTIFY|" + player.getUsername() + " left the server");
        GameServer.broadcastConnectedList();
        GameServer.broadcastWaitingList();

        if (!gameRunning && wasWaiting && GameServer.getWaitingRoom().size() > 1) {
            onWaitingRoomUpdated();
        }

        if (!gameRunning && GameServer.getWaitingRoom().size() > 1) {
            onWaitingRoomUpdated();
        }
    }

    private void broadcastScores() {
        StringBuilder sb = new StringBuilder("SCORES|");
        for (int i = 0; i < currentPlayers.size(); i++) {
            Player player = currentPlayers.get(i);
            sb.append(player.getUsername()).append(":").append(player.getScore());
            if (i < currentPlayers.size() - 1) {
                sb.append(",");
            }
        }
        broadcastToCurrentPlayers(sb.toString());
    }

    private void broadcastToCurrentPlayers(String message) {
        for (Player player : currentPlayers) {
            player.getHandler().send(message);
        }
    }
}