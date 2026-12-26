package solverservice;

import common.Config;
import common.CoordinatorClient;
import common.GameConnection;
import common.JsonMessage;
import common.Task;
import common.Theme;
import java.awt.*;
import java.io.IOException;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// Dritarja e lojtarit (Solver Service): merr detyrat nga serveri dhe dergon pergjigjet.
public class SolverGUI extends JFrame {
    private JTextField nameField;
    private JTextField addressField;
    private JTextField coordinatorField;
    private JButton connectButton;

    private JLabel scoreLabel;
    private JLabel roundLabel;
    private JLabel progressLabel;
    private JPanel questionsPanel;

    private int totalPoints = 0;
    private int maximumPoints = 0;
    private int completedTasks = 0;

    public SolverGUI() {
        setTitle("Task Battle - Player");
        setIconImage(Theme.logo(64).getImage());
        setSize(1050, 700);
        setMinimumSize(new Dimension(850, 600));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        showLogin();
    }

    // ===================== EKRANI 1: HYRJA =====================

    private void showLogin() {
        JPanel loginPanel = Theme.createRoundedPanel(null);
        loginPanel.setLayout(new BoxLayout(loginPanel, BoxLayout.Y_AXIS));
        loginPanel.setBorder(new EmptyBorder(40, 45, 40, 45));
        loginPanel.setPreferredSize(new Dimension(440, 500));

        JLabel title = Theme.createLabel("TASK BATTLE", 28, Theme.LAVENDER);
        title.setIcon(Theme.logo(44));
        title.setIconTextGap(10);
        JLabel subtitle = Theme.createLabel("Ready for a challenge?", 16, Theme.GRAY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        loginPanel.add(title);
        loginPanel.add(Box.createVerticalStrut(10));
        loginPanel.add(subtitle);
        loginPanel.add(Box.createVerticalStrut(30));

        nameField = Theme.createTextField();
        addressField = Theme.createTextField();
        addressField.setText("localhost");
        coordinatorField = Theme.createTextField();

        addLoginField(loginPanel, "Player Name", nameField);
        addLoginField(loginPanel, "Server Address (empty = ask Coordinator)", addressField);
        addLoginField(loginPanel, "Coordinator Address (optional)", coordinatorField);
        loginPanel.add(Box.createVerticalStrut(7));

        connectButton = Theme.createButton("Join Game", Theme.PURPLE);
        connectButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        connectButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 45));
        connectButton.addActionListener(e -> connectToServer());
        loginPanel.add(connectButton);

        JPanel mainPanel = new JPanel(new GridBagLayout()); // GridBagLayout e vendos panelin ne qender
        mainPanel.setBackground(Theme.BACKGROUND);
        mainPanel.add(loginPanel);

        setContentPane(mainPanel);
        revalidate();
        repaint();
    }

    private void addLoginField(JPanel panel, String text, JTextField field) {
        JLabel label = Theme.createLabel(text, 15, Theme.WHITE);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        field.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(label);
        panel.add(Box.createVerticalStrut(8));
        panel.add(field);
        panel.add(Box.createVerticalStrut(18));
    }

    private void connectToServer() {
        String playerName = nameField.getText().trim();
        String typedAddress = addressField.getText().trim();
        String coordinatorIp = coordinatorField.getText().trim();

        if (playerName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter your name.");
            return;
        }
        if (typedAddress.isEmpty() && coordinatorIp.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please enter the server address or the Coordinator address.");
            return;
        }

        connectButton.setEnabled(false);
        connectButton.setText("Connecting...");

        // Lidhja behet ne nje thread tjeter qe dritarja te mos bllokohet.
        Thread gameThread = new Thread(() -> {
            Socket socket = null;
            try {
                String address = typedAddress;
                if (address.isEmpty()) {
                    address = CoordinatorClient.find(coordinatorIp, "TASK");
                    if (address == null) {
                        throw new IOException("The Coordinator could not find the Task Service.");
                    }
                }

                socket = new Socket(address, Config.TASK_PORT);
                GameConnection connection = new GameConnection(socket);
                connection.send("join", Map.of("player", playerName));
                int numberOfTasks = connection.expect("welcome").number("taskCount");

                if (!coordinatorIp.isEmpty()) {
                    CoordinatorClient.register(coordinatorIp, "SOLVER", playerName);
                }

                totalPoints = 0;
                completedTasks = 0;
                maximumPoints = 0;

                SwingUtilities.invokeAndWait(() -> showGame(playerName, numberOfTasks));
                playGame(connection, numberOfTasks, address);
            } catch (Exception e) {
                System.out.println("Connection error: " + e.getMessage());
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this, "Connection error: " + e.getMessage());
                    showLogin();
                });
            } finally {
                CoordinatorClient.unregister();
                try {
                    if (socket != null) {
                        socket.close();
                    }
                } catch (IOException e) {
                    System.out.println(e.getMessage());
                }
            }
        });
        gameThread.start();
    }

    // ===================== EKRANI 2: LOJA =====================

    private void showGame(String playerName, int numberOfTasks) {
        JLabel title = Theme.createLabel("TASK BATTLE", 28, Theme.LAVENDER);
        title.setIcon(Theme.logo(44));
        title.setIconTextGap(10);
        JLabel statusLabel = Theme.createLabel("CONNECTED", 14, Theme.GREEN);

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(Theme.BACKGROUND);
        titlePanel.add(title, BorderLayout.WEST);
        titlePanel.add(statusLabel, BorderLayout.EAST);

        roundLabel = Theme.createLabel("1", 22, Theme.LAVENDER);
        scoreLabel = Theme.createLabel("0", 22, Theme.GOLD);

        JPanel statistics = new JPanel(new GridLayout(1, 3, 20, 0));
        statistics.setBackground(Theme.BACKGROUND);
        statistics.add(Theme.createStatCard("PLAYER", Theme.createLabel(playerName, 22, Theme.WHITE)));
        statistics.add(Theme.createStatCard("ROUND", roundLabel));
        statistics.add(Theme.createStatCard("TOTAL POINTS", scoreLabel));

        JPanel header = new JPanel(new BorderLayout(10, 10));
        header.setBackground(Theme.BACKGROUND);
        header.add(titlePanel, BorderLayout.NORTH);
        header.add(statistics, BorderLayout.CENTER);

        questionsPanel = new JPanel(new GridLayout(1, 0, 20, 0));
        questionsPanel.setBackground(Theme.BACKGROUND);

        progressLabel = Theme.createLabel("Challenges completed: 0 / " + numberOfTasks, 16, Theme.GRAY);
        progressLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel mainPanel = new JPanel(new BorderLayout(16, 10));
        mainPanel.setBackground(Theme.BACKGROUND);
        mainPanel.setBorder(new EmptyBorder(12, 22, 12, 22));
        mainPanel.add(header, BorderLayout.NORTH);
        mainPanel.add(questionsPanel, BorderLayout.CENTER);
        mainPanel.add(progressLabel, BorderLayout.SOUTH);

        setContentPane(mainPanel);
        revalidate();
        repaint();
    }

    // Punon ne gameThread. Merr detyrat raund pas raundi dhe dergon pergjigjet.
    private void playGame(GameConnection connection, int numberOfTasks, String host)
            throws Exception {
        correct = expired = 0;

        int round = 1;

        while (completedTasks < numberOfTasks) {
            // 1. Serveri dergon sa detyra ka ky raund, pastaj vete detyrat.
            int count = connection.expect("round").number("count");
            Task[] tasks = new Task[count];
            for (int i = 0; i < count; i++) {
                tasks[i] = connection.readTask();
                System.out.println("Received task " + tasks[i].getId());
                maximumPoints += tasks[i].getPoints();
            }

            // 2. Shfaqim nje karte per secilen detyre.
            BlockingQueue<QuestionCard> answers = new LinkedBlockingQueue<>();
            int currentRound = round;

            SwingUtilities.invokeAndWait(() -> {
                questionsPanel.removeAll();
                roundLabel.setText(String.valueOf(currentRound));
                for (Task task : tasks) {
                    questionsPanel.add(new QuestionCard(task, answers));
                }
                questionsPanel.revalidate();
                questionsPanel.repaint();
            });
            connection.send("roundReady", Map.of());

            // 3. Presim pergjigjet (sipas radhes qe lojtari i jep) dhe i dergojme te serveri.
            for (int i = 0; i < count; i++) {
                QuestionCard card = answers.take();
                connection.sendAnswer(card.getTask().getId(), card.getAnswer());

                JsonMessage reply = connection.expect("answerResult");
                String result = reply.string("message");
                if (result.startsWith("Correct!")) {
                    correct++;
                } else if (result.startsWith("Time expired")) {
                    expired++;
                }
                totalPoints += reply.number("points");
                completedTasks++;

                int score = totalPoints;
                int completed = completedTasks;
                SwingUtilities.invokeAndWait(() -> {
                    card.showResult(result);
                    scoreLabel.setText(String.valueOf(score));
                    progressLabel.setText("Challenges completed: " + completed + " / " + numberOfTasks);
                });
            }

            Thread.sleep(1200); // pak kohe qe lojtari ta shohe rezultatin
            round++;
        }

        // 4. Ne fund serveri dergon piket totale dhe renditjen nga Score Service.
        JsonMessage summary = connection.expect("gameResult");
        int finalScore = summary.number("points");
        String leaderboard = summary.string("leaderboard");
        String id = summary.string("gameId");
        SwingUtilities.invokeLater(() -> showResults(finalScore, leaderboard, host, id));
    }

    // ===================== EKRANI 3: REZULTATET =====================

    private int correct, expired;

    private void showResults(int score, String leaderboard, String host, String id) {
        String playerName = nameField.getText().trim();
        int percentage = maximumPoints == 0 ? 0 : Math.round(score * 100f / maximumPoints);

        JLabel title = Theme.createLabel("GAME COMPLETED", 30, Theme.LAVENDER);
        title.setIcon(Theme.logo(65));
        title.setIconTextGap(15);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel statistics = new JPanel(new GridLayout(1, 3, 18, 0));
        statistics.setBackground(Theme.BACKGROUND);
        statistics.add(Theme.createStatCard("PLAYER", Theme.createLabel(playerName, 24, Theme.WHITE)));
        statistics.add(Theme.createStatCard("YOUR SCORE",
                Theme.createLabel(score + " / " + maximumPoints, 24, Theme.GOLD)));
        statistics.add(Theme.createStatCard("PERFORMANCE",
                Theme.createLabel(percentage + "%", 24, Theme.LAVENDER)));

        JProgressBar progressBar = new JProgressBar(0, 100);
        progressBar.setValue(percentage);
        progressBar.setForeground(Theme.PURPLE);
        progressBar.setBackground(Theme.SECONDARY);
        progressBar.setBorderPainted(false);
        progressBar.setPreferredSize(new Dimension(0, 12));

        JPanel topPanel = new JPanel(new BorderLayout(15, 9));
        topPanel.setBackground(Theme.BACKGROUND);
        topPanel.add(title, BorderLayout.NORTH);
        topPanel.add(statistics, BorderLayout.CENTER);
        JPanel summary = new JPanel(new BorderLayout(0, 7));
        summary.setOpaque(false);
        summary.add(progressBar, BorderLayout.NORTH);
        JLabel counts = Theme.createLabel("Correct   " + correct + "       Incorrect   "
                + (completedTasks - correct - expired) + "       Time expired   " + expired, 16,
                Theme.LAVENDER);
        counts.setHorizontalAlignment(SwingConstants.CENTER);
        summary.add(counts, BorderLayout.CENTER);
        topPanel.add(summary, BorderLayout.SOUTH);

        // Tabela e renditjes
        DefaultTableModel model = Theme.createTableModel("Rank", "Player", "Points");
        String game = fillLeaderboard(model, leaderboard);

        JTable table = new JTable(model);
        Theme.styleTable(table, 42, 40, Theme.LAVENDER, 16);
        table.setDefaultRenderer(Object.class, new LeaderboardRenderer(playerName));

        JScrollPane scroll = new JScrollPane(table);
        Theme.styleScrollPane(scroll);

        JPanel rankingPanel = Theme.createRoundedPanel(new BorderLayout(15, 15));
        rankingPanel.setBorder(new EmptyBorder(20, 25, 20, 25));
        rankingPanel.add(Theme.createLabel("Live rankings   /   Best scores", 21, Theme.WHITE),
                BorderLayout.NORTH);

        rankingPanel.add(scroll, BorderLayout.CENTER);
        JLabel state = Theme.createLabel("", 13, Theme.GRAY);
        rankingPanel.add(state, BorderLayout.SOUTH);
        String caption = "Game: " + id.split("::", 2)[0] + "    /    ";
        state.setText(
                caption + (game.isEmpty() ? leaderboard : "Updates every 2 seconds as players finish"));
        // Leximi i rrjetit behet jashte thread-it te Swing.
        var worker = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(job -> {
            Thread t = new Thread(job, "Live rankings");
            t.setDaemon(true);
            return t;
        });
        rankingPanel.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.DISPLAYABILITY_CHANGED) != 0
                    && !rankingPanel.isDisplayable())
                worker.shutdownNow();
        });
        worker.scheduleWithFixedDelay(() -> {
            String response;
            try (Socket socket = new Socket()) {
                socket.connect(new java.net.InetSocketAddress(host, Config.TASK_PORT), 2500);
                socket.setSoTimeout(4000);
                GameConnection connection = new GameConnection(socket);
                connection.send("board", Map.of("gameId", id));
                response = connection.expect("leaderboard").string("message");
            } catch (IOException ex) {
                response = "Updates paused. Reconnecting...";
            }
            String board = response;
            SwingUtilities.invokeLater(() -> {
                if (!rankingPanel.isDisplayable())
                    return;
                if (board.startsWith("Game removed"))
                    model.setRowCount(0);
                if (!board.contains("====== LEADERBOARD")) {
                    state.setText(caption + board);
                    return;
                }
                model.setRowCount(0);
                fillLeaderboard(model, board);
                state.setText(caption + "Updates every 2 seconds as players finish");
            });
        }, 2, 2, java.util.concurrent.TimeUnit.SECONDS);

        JButton playAgain = Theme.createButton("Play Again", Theme.PURPLE);
        JButton exitButton = Theme.createButton("Exit", Theme.SECONDARY);
        playAgain.addActionListener(e -> showLogin());
        exitButton.addActionListener(e -> dispose());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        footer.setBackground(Theme.BACKGROUND);
        footer.add(playAgain);
        footer.add(exitButton);

        JPanel mainPanel = new JPanel(new BorderLayout(20, 20));
        mainPanel.setBackground(Theme.BACKGROUND);
        mainPanel.setBorder(new EmptyBorder(14, 26, 14, 26));
        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(rankingPanel, BorderLayout.CENTER);
        mainPanel.add(footer, BorderLayout.SOUTH);

        setContentPane(mainPanel);
        revalidate();
        repaint();
    }

    // Leaderboard-i vjen si tekst nga Score Service, p.sh.:
    //   Game: Kuizi
    //   1. Ana - 30 points
    // Rreshtat e lojtareve i fusim ne tabele. Kthen rreshtin "Game: ...".
    private String fillLeaderboard(DefaultTableModel model, String leaderboard) {
        // (numri). (emri) - (piket) points
        Pattern playerLine = Pattern.compile("^(\\d+)\\.\\s+(.+)\\s+-\\s+(\\d+)\\s+points$");
        String game = "";

        for (String line : leaderboard.split("\\R")) {
            line = line.trim();

            if (line.startsWith("Game:")) {
                game = "Game: " + line.substring(5).trim().split("::")[0];
            }

            Matcher matcher = playerLine.matcher(line);
            if (matcher.matches()) {
                model.addRow(new Object[] { matcher.group(1), matcher.group(2), matcher.group(3) });
            }
        }
        return game;
    }

    // Ngjyros renditjen dhe e thekson rreshtin e lojtarit aktual me "(You)".
    private static class LeaderboardRenderer extends DefaultTableCellRenderer {
        private final String playerName;

        LeaderboardRenderer(String playerName) {
            this.playerName = playerName;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(new Font("Segoe UI", Font.BOLD, 16));

            String rowPlayer = table.getValueAt(row, 1).toString();
            boolean isMe = rowPlayer.equalsIgnoreCase(playerName);

            if (isMe && column == 1) {
                setText(rowPlayer + " (You)");
            }

            if (selected) {
                setBackground(Theme.PURPLE);
                setForeground(Theme.WHITE);
                return this;
            }

            if (isMe) {
                setBackground(new Color(76, 45, 115));
            } else {
                setBackground(row % 2 == 0 ? Theme.PANEL : Theme.ROW_ALT);
            }
            setForeground(Theme.rankColor(row));
            return this;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SolverGUI().setVisible(true));
    }
}
