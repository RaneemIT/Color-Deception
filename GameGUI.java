package client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.net.URL;

public class GameGUI extends JFrame {

    private CardLayout cardLayout;
    private JPanel cards;

    private JTextField usernameField;
    private JButton connectButton;
    private JButton playButton;
    private JButton leaveWaitingButton;
    private JButton leaveGameButton;
    private JButton submitButton;
    private JTextField answerField;

    private DefaultListModel<String> connectedModel;
    private DefaultListModel<String> waitingModel;

    private JList<String> connectedList;
    private JList<String> waitingList;

    private JTextArea waitingNotifications;
    private JTextArea optionsArea;

    private JLabel questionLabel;
    private JLabel roundLabel;
    private JLabel timerLabel;
    private JLabel imageLabel;
    private JLabel scoreLabel;

    private GameClient client;
    private boolean connected = false;

    private final Color bgColor = new Color(245, 239, 255);
    private final Color panelColor = Color.WHITE;
    private final Color buttonColor = new Color(120, 90, 200);
    private final Color titleColor = new Color(70, 50, 120);

    public GameGUI() {
        initComponents();
    }

    private void initComponents() {
        setTitle("Color Deception");
        setSize(1050, 760);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        cards = new JPanel(cardLayout);

        connectedModel = new DefaultListModel<>();
        waitingModel = new DefaultListModel<>();

        cards.add(createHomeScreen(), "HOME");
        cards.add(createWaitingScreen(), "WAITING");
        cards.add(createGameScreen(), "GAME");

        setContentPane(cards);
        cardLayout.show(cards, "HOME");
    }

    private JPanel createBackgroundPanel(String imageName) {
        return new JPanel(new BorderLayout()) {
            Image bg = new ImageIcon(getClass().getResource("/client/images/" + imageName)).getImage();

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(bg, 0, 0, getWidth(), getHeight(), this);
            }
        };
    }

    private JPanel createHomeScreen() {
        JPanel panel = createBackgroundPanel("login_bg.jpg");
        panel.setLayout(new BorderLayout());
        panel.setBorder(new EmptyBorder(35, 60, 35, 60));

        JPanel loginCard = new JPanel(new GridBagLayout());
        loginCard.setBorder(new EmptyBorder(220, 20, -230, 20));
        loginCard.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 12, 10, 12);

        JLabel userLabel = new JLabel("Player Name:");
        userLabel.setFont(new Font("Arial", Font.BOLD, 18));
        userLabel.setForeground(Color.WHITE);

        usernameField = new JTextField(18);
        usernameField.setFont(new Font("Arial", Font.PLAIN, 17));
        usernameField.setPreferredSize(new Dimension(280, 38));

        connectButton = new JButton("Connect");
        styleButton(connectButton, new Color(150, 40, 220));
        connectButton.setPreferredSize(new Dimension(160, 42));

        gbc.gridx = 0;
        gbc.gridy = 0;
        loginCard.add(userLabel, gbc);

        gbc.gridx = 1;
        loginCard.add(usernameField, gbc);

        gbc.gridx = 2;
        loginCard.add(connectButton, gbc);

        JPanel bottomWrapper = new JPanel(new BorderLayout());
        bottomWrapper.setOpaque(false);
        bottomWrapper.add(loginCard, BorderLayout.CENTER);

        panel.add(bottomWrapper, BorderLayout.CENTER);

        connectButton.addActionListener(e -> connectToServer());

        return panel;
    }

    private JPanel createWaitingScreen() {
        JPanel panel = createBackgroundPanel("app_bg.jpg");
        panel.setLayout(new BorderLayout(15, 15));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        connectedList = new JList<>(connectedModel);
        waitingList = new JList<>(waitingModel);

        connectedList.setFont(new Font("Arial", Font.PLAIN, 16));
        waitingList.setFont(new Font("Arial", Font.PLAIN, 16));

        JPanel listsPanel = new JPanel(new GridLayout(1, 2, 20, 20));
        listsPanel.setOpaque(false);
        listsPanel.add(createBox("Connected Players", new JScrollPane(connectedList)));
        listsPanel.add(createBox("Players in Waiting Room", new JScrollPane(waitingList)));

        playButton = new JButton("Play");
        styleButton(playButton, buttonColor);

        leaveWaitingButton = new JButton("Leave");
        styleButton(leaveWaitingButton, new Color(180, 70, 70));
        leaveWaitingButton.setEnabled(false);

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        buttonsPanel.setOpaque(false);
        buttonsPanel.add(playButton);
        buttonsPanel.add(leaveWaitingButton);

        waitingNotifications = createNotificationArea();
        JPanel notifyPanel = createBox("Notifications", new JScrollPane(waitingNotifications));
        notifyPanel.setPreferredSize(new Dimension(0, 130));

        panel.add(buttonsPanel, BorderLayout.NORTH);
        panel.add(listsPanel, BorderLayout.CENTER);
        panel.add(notifyPanel, BorderLayout.SOUTH);

        playButton.addActionListener(e -> sendPlayRequest());
        leaveWaitingButton.addActionListener(e -> leaveGameOrQueue());

        return panel;
    }

    private JPanel createGameScreen() {
        JPanel panel = createBackgroundPanel("app_bg.jpg");
        panel.setLayout(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);

        roundLabel = new JLabel("Round: -");
        roundLabel.setFont(new Font("Arial", Font.BOLD, 18));
        roundLabel.setForeground(Color.WHITE);

        timerLabel = new JLabel("Time: -", SwingConstants.CENTER);
        timerLabel.setFont(new Font("Arial", Font.BOLD, 18));
        timerLabel.setForeground(new Color(255, 220, 80));

        scoreLabel = new JLabel("Scores: -", SwingConstants.RIGHT);
        scoreLabel.setFont(new Font("Arial", Font.BOLD, 15));
        scoreLabel.setForeground(Color.WHITE);

        topPanel.add(roundLabel, BorderLayout.WEST);
        topPanel.add(timerLabel, BorderLayout.CENTER);
        topPanel.add(scoreLabel, BorderLayout.EAST);

        questionLabel = new JLabel("Question will appear here", SwingConstants.CENTER);
        questionLabel.setFont(new Font("Arial", Font.BOLD, 23));
        questionLabel.setForeground(titleColor);

        imageLabel = new JLabel("No Image", SwingConstants.CENTER);
        imageLabel.setPreferredSize(new Dimension(820, 500));
        imageLabel.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 240), 1));
        imageLabel.setOpaque(true);
        imageLabel.setBackground(Color.WHITE);

        optionsArea = new JTextArea();
        optionsArea.setEditable(false);
        optionsArea.setFont(new Font("Arial", Font.BOLD, 18));
        optionsArea.setBackground(Color.WHITE);
        optionsArea.setLineWrap(true);
        optionsArea.setWrapStyleWord(true);
        optionsArea.setMargin(new Insets(10, 10, 10, 10));

        JPanel gameCenter = new JPanel(new BorderLayout(10, 10));
        gameCenter.setBackground(new Color(255, 255, 255, 220));
        gameCenter.setBorder(new EmptyBorder(10, 10, 10, 10));
        gameCenter.add(questionLabel, BorderLayout.NORTH);
        gameCenter.add(imageLabel, BorderLayout.CENTER);
        gameCenter.add(new JScrollPane(optionsArea), BorderLayout.SOUTH);

        JPanel answerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 8));
        answerPanel.setOpaque(false);

        JLabel answerLabel = new JLabel("Enter option number:");
        answerLabel.setFont(new Font("Arial", Font.BOLD, 16));
        answerLabel.setForeground(Color.WHITE);

        answerField = new JTextField(8);
        answerField.setFont(new Font("Arial", Font.PLAIN, 16));
        answerField.setEnabled(false);

        submitButton = new JButton("Submit");
        styleButton(submitButton, buttonColor);
        submitButton.setEnabled(false);

        leaveGameButton = new JButton("Leave");
        styleButton(leaveGameButton, new Color(180, 70, 70));

        answerPanel.add(answerLabel);
        answerPanel.add(answerField);
        answerPanel.add(submitButton);
        answerPanel.add(leaveGameButton);

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(gameCenter, BorderLayout.CENTER);
        panel.add(answerPanel, BorderLayout.SOUTH);

        submitButton.addActionListener(e -> sendNumericAnswer());
        leaveGameButton.addActionListener(e -> leaveGameOrQueue());

        return panel;
    }

    private JPanel createBox(String title, Component body) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(new Color(255, 255, 255, 220));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 210, 230), 1),
                new EmptyBorder(12, 12, 12, 12)
        ));

        JLabel label = new JLabel(title, SwingConstants.CENTER);
        label.setFont(new Font("Arial", Font.BOLD, 20));
        label.setForeground(titleColor);

        panel.add(label, BorderLayout.NORTH);
        panel.add(body, BorderLayout.CENTER);

        return panel;
    }

    private JTextArea createNotificationArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font("Arial", Font.PLAIN, 15));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(Color.WHITE);
        area.setMargin(new Insets(10, 10, 10, 10));
        return area;
    }

    private void styleButton(JButton button, Color bg) {
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setBackground(bg);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(130, 38));
    }

    private void connectToServer() {
        String username = usernameField.getText().trim();

        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a username");
            return;
        }

        if (!connected) {
            try {
                client = new GameClient("10.6.196.167", 1010, this);
                connected = true;
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Could not connect to server");
                return;
            }
        }

        client.send("CONNECT|" + username);
    }

    private void sendPlayRequest() {
        if (client == null) {
            showNotification("You are not connected");
            return;
        }

        client.send("PLAY_REQUEST|" + usernameField.getText().trim());
    }

    private void sendNumericAnswer() {
        if (client == null) {
            return;
        }

        String answer = answerField.getText().trim();

        if (answer.isEmpty()) {
            return;
        }

        client.send(answer);
        answerField.setText("");
        answerField.setEnabled(false);
        submitButton.setEnabled(false);
    }

    private void leaveGameOrQueue() {
        if (client == null) {
            return;
        }

        client.send("LEAVE");
    }

    public void handleServerMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            String[] parts = message.split("\\|", 5);
            String type = parts[0];
            String data = parts.length > 1 ? parts[1] : "";

            switch (type) {
                case "CONNECTED":
                    showNotification(data);
                    connectButton.setEnabled(false);
                    usernameField.setEditable(false);
                    playButton.setEnabled(true);
                    cardLayout.show(cards, "WAITING");
                    break;

                case "QUEUED":
                    showNotification(data);
                    playButton.setEnabled(false);
                    leaveWaitingButton.setEnabled(true);
                    break;

                case "NOTIFY":
                    showNotification(data);
                    break;

                case "CONNECTED_LIST":
                    updateList(connectedModel, data);
                    break;

                case "WAITING_LIST":
                    updateList(waitingModel, data);
                    break;

                case "GAME_STARTED":
                    showGameStartDialog();
                    answerField.setEnabled(true);
                    submitButton.setEnabled(true);
                    cardLayout.show(cards, "GAME");
                    break;

                case "QUESTION":
                    if (parts.length >= 5) {
                        roundLabel.setText("Round: " + parts[1]);
                        loadQuestionImage(parts[2]);
                        questionLabel.setText(parts[3]);
                        optionsArea.setText(parts[4].replace("~", "\n"));
                        answerField.setEnabled(true);
                        submitButton.setEnabled(true);
                        answerField.requestFocus();
                    }
                    break;

                case "ROUND_TIME":
                    timerLabel.setText("Time: " + data);
                    break;

                case "ROUND_RESULT":
                    handleRoundResult(parts, data);
                    break;

                case "SCORES":
                    scoreLabel.setText("Scores: " + data.replace(",", " | "));
                    break;

                case "LEFT_WAITING":
                    showNotification(data);
                    playButton.setEnabled(true);
                    leaveWaitingButton.setEnabled(false);
                    cardLayout.show(cards, "WAITING");
                    break;

                case "LEFT_GAME":
                    playButton.setEnabled(true);
                    leaveWaitingButton.setEnabled(false);
                    answerField.setEnabled(false);
                    submitButton.setEnabled(false);
                    timerLabel.setText("Time: -");
                    cardLayout.show(cards, "WAITING");
                    break;

                case "GAME_ENDED":
                    showFinalWinnerDialog(data);
                    break;

                case "ERROR":
                    showNotification("Error: " + data);
                    break;
            }
        });
    }

    private void handleRoundResult(String[] parts, String data) {
        answerField.setEnabled(false);
        submitButton.setEnabled(false);

        String myName = usernameField.getText().trim();

        if (data.startsWith("Winner:")) {
            String winner = data.replace("Winner:", "").trim();

            if (winner.equalsIgnoreCase(myName)) {
                showRoundDialog("Correct Answer!", "Great! You answered correctly.", new Color(40, 150, 80), 2500);
            } else {
                showRoundDialog("Round Ended", "Someone answered correctly.", new Color(80, 90, 160), 2500);
            }
        } else {
            showRoundDialog("No Correct Answer", "No one answered correctly.", new Color(180, 90, 40), 2500);
        }

        String currentRound = roundLabel.getText().replace("Round: ", "").trim();
        if (!currentRound.equals("5")) {
            showNextRoundDialog();
        }
    }

    private void showGameStartDialog() {
        showRoundDialog("Game Started", "Get ready!", titleColor, 2000);
    }

    private void showNextRoundDialog() {
        Timer timer = new Timer(2600, e -> {
            showRoundDialog("Next Round", "The next round will start soon.", titleColor, 1800);
            ((Timer) e.getSource()).stop();
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void showRoundDialog(String title, String text, Color color, int duration) {
        JDialog dialog = new JDialog(this, false);
        dialog.setUndecorated(true);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 3),
                new EmptyBorder(25, 45, 25, 45)
        ));

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        titleLabel.setForeground(color);

        JLabel textLabel = new JLabel(text, SwingConstants.CENTER);
        textLabel.setFont(new Font("Arial", Font.PLAIN, 20));

        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(textLabel, BorderLayout.CENTER);

        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        Timer timer = new Timer(duration, e -> {
            dialog.dispose();
            ((Timer) e.getSource()).stop();
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void showFinalWinnerDialog(String winnerText) {
        JDialog dialog = new JDialog(this, false);
        dialog.setUndecorated(true);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 170, 40), 4),
                new EmptyBorder(35, 60, 35, 60)
        ));

        JLabel titleLabel = new JLabel("Final Winner", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 36));
        titleLabel.setForeground(new Color(180, 130, 20));

        JLabel winnerLabel = new JLabel(winnerText, SwingConstants.CENTER);
        winnerLabel.setFont(new Font("Arial", Font.BOLD, 26));
        winnerLabel.setForeground(titleColor);

        JLabel waitLabel = new JLabel("Returning to Waiting Room in 10 seconds...", SwingConstants.CENTER);
        waitLabel.setFont(new Font("Arial", Font.PLAIN, 16));

        panel.add(titleLabel, BorderLayout.NORTH);
        panel.add(winnerLabel, BorderLayout.CENTER);
        panel.add(waitLabel, BorderLayout.SOUTH);

        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        Timer timer = new Timer(10000, e -> {
            dialog.dispose();

            playButton.setEnabled(true);
            leaveWaitingButton.setEnabled(false);
            answerField.setEnabled(false);
            submitButton.setEnabled(false);
            timerLabel.setText("Time: -");
            roundLabel.setText("Round: -");
            questionLabel.setText("Question will appear here");
            imageLabel.setIcon(null);
            imageLabel.setText("No Image");
            optionsArea.setText("");
            scoreLabel.setText("Scores: -");

            cardLayout.show(cards, "WAITING");

            ((Timer) e.getSource()).stop();
        });
        timer.setRepeats(false);
        timer.start();
    }

    private void loadQuestionImage(String imageName) {
        URL imageUrl = getClass().getResource("/client/images/" + imageName);

        if (imageUrl == null) {
            imageLabel.setIcon(null);
            imageLabel.setText("Image not found: " + imageName);
            return;
        }

        ImageIcon icon = new ImageIcon(imageUrl);
        Image scaledImage = icon.getImage().getScaledInstance(820, 500, Image.SCALE_SMOOTH);
        imageLabel.setText("");
        imageLabel.setIcon(new ImageIcon(scaledImage));
    }

    private void updateList(DefaultListModel<String> model, String csv) {
        model.clear();

        if (csv == null || csv.trim().isEmpty()) {
            return;
        }

        String[] names = csv.split(",");
        for (String name : names) {
            if (!name.trim().isEmpty()) {
                model.addElement(name.trim());
            }
        }
    }

    public void showNotification(String text) {
        if (waitingNotifications != null) {
            waitingNotifications.append(text + "\n");
            waitingNotifications.setCaretPosition(waitingNotifications.getDocument().getLength());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            GameGUI gui = new GameGUI();
            gui.setVisible(true);
        });
    }
}