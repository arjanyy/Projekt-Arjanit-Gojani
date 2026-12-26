package taskservice;

import common.Config;
import common.CoordinatorClient;
import common.Task;
import common.Theme;
import java.awt.*;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

// Dritarja e Task Service: krijon detyrat dhe nis serverin per lojtaret.
public class TaskGUI extends JFrame {
    private TaskManager taskManager = new TaskManager();

    private JTextField categoryField;
    private JTextField questionField;
    private JTextField answerField;
    private JTextField pointsField;
    private JTextField timeField;

    private JLabel statusLabel;
    private JLabel totalTasksLabel;
    private JLabel totalPointsLabel;
    private JLabel onlineLabel;

    private JButton addButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton defaultButton;
    private JButton startButton;

    private DefaultTableModel tableModel;
    private JTable table;

    private volatile ServerSocket serverSocket;
    private volatile boolean serverRunning = false;

    // Lojtaret online: socket-i -> emri (ndryshohet vetem ne thread-in e GUI-se)
    private final Map<Socket, String> players = new LinkedHashMap<>();

    // Te gjitha lidhjet e hapura. Set "thread-safe" sepse e ndryshojne disa thread-a.
    private final Set<Socket> connectedClients = ConcurrentHashMap.newKeySet();

    public TaskGUI() {
        ScoreDelivery.start();

        setTitle("Task Battle - Challenge Manager");
        setIconImage(Theme.logo(64).getImage());
        setSize(1000, 650);
        setMinimumSize(new Dimension(800, 500));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBackground(Theme.BACKGROUND);
        mainPanel.setBorder(new EmptyBorder(18, 22, 18, 22));
        setContentPane(mainPanel);

        mainPanel.add(createHeader(), BorderLayout.NORTH);
        mainPanel.add(createContent(), BorderLayout.CENTER);
        mainPanel.add(createFooter(), BorderLayout.SOUTH);
        refreshTable();
    }

    // ===================== PAMJA =====================

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BACKGROUND);

        JLabel title = Theme.createLabel("TASK BATTLE", 32, Theme.LAVENDER);
        title.setIcon(Theme.logo(60));
        title.setIconTextGap(15);

        JLabel subtitle = new JLabel("Challenge Manager | Create and manage your game");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        subtitle.setForeground(Theme.GRAY);

        statusLabel = Theme.createLabel("SERVER OFFLINE", 14, Theme.RED);

        header.add(title, BorderLayout.WEST);
        header.add(statusLabel, BorderLayout.EAST);
        header.add(subtitle, BorderLayout.SOUTH);
        return header;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout(20, 20));
        content.setBackground(Theme.BACKGROUND);
        content.add(createForm(), BorderLayout.WEST);
        content.add(createTaskPanel(), BorderLayout.CENTER);
        return content;
    }

    // Forma ne te majte per krijimin e nje detyre te re.
    private JPanel createForm() {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Theme.PANEL);
        form.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = Theme.createLabel("Create a Challenge", 21, Theme.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        form.add(Box.createVerticalStrut(15));

        categoryField = Theme.createTextField();
        questionField = Theme.createTextField();
        answerField = Theme.createTextField();
        pointsField = Theme.createTextField();
        timeField = Theme.createTextField();

        addField(form, "Category", categoryField);
        addField(form, "Question", questionField);
        addField(form, "Correct Answer", answerField);

        // Piket dhe koha ne te njejtin rresht
        JPanel numberPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        numberPanel.setBackground(Theme.PANEL);
        numberPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        numberPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 65));
        numberPanel.add(createSmallField("Points", pointsField));
        numberPanel.add(createSmallField("Time Limit (s)", timeField));
        form.add(numberPanel);

        JScrollPane scroll = new JScrollPane(form);
        Theme.styleScrollPane(scroll);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        addButton = Theme.createButton("+ Add Challenge", Theme.PURPLE);
        addButton.addActionListener(e -> addTask());

        JPanel buttonPanel = new JPanel(new BorderLayout());
        buttonPanel.setBackground(Theme.PANEL);
        buttonPanel.setBorder(new EmptyBorder(10, 22, 20, 22));
        buttonPanel.add(addButton, BorderLayout.CENTER);

        JPanel container = Theme.createRoundedPanel(new BorderLayout());
        container.setBorder(new EmptyBorder(8, 8, 8, 8));
        container.setPreferredSize(new Dimension(330, 400));
        container.add(scroll, BorderLayout.CENTER);
        container.add(buttonPanel, BorderLayout.SOUTH);
        return container;
    }

    private void addField(JPanel panel, String text, JTextField field) {
        JLabel label = Theme.createLabel(text, 14, Theme.GRAY);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(label);
        panel.add(Box.createVerticalStrut(5));
        panel.add(field);
        panel.add(Box.createVerticalStrut(13));
    }

    private JPanel createSmallField(String text, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(Theme.PANEL);
        panel.add(Theme.createLabel(text, 14, Theme.GRAY), BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    // Statistikat lart dhe tabela me detyrat.
    private JPanel createTaskPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 20));
        panel.setBackground(Theme.BACKGROUND);

        totalTasksLabel = Theme.createLabel("0", 32, Theme.LAVENDER);
        totalPointsLabel = Theme.createLabel("0", 32, Theme.GOLD);
        onlineLabel = Theme.createLabel("0", 24, Theme.GREEN);

        JPanel statistics = new JPanel(new GridLayout(1, 3, 15, 0));
        statistics.setBackground(Theme.BACKGROUND);
        statistics.add(createStatCard("Total Challenges", totalTasksLabel));
        statistics.add(createStatCard("Total Points", totalPointsLabel));
        statistics.add(createStatCard("Active Players", onlineLabel));
        panel.add(statistics, BorderLayout.NORTH);

        tableModel = Theme.createTableModel("ID", "Category", "Question", "Points", "Time");
        table = new JTable(tableModel);
        Theme.styleTable(table, 38, 42, Theme.WHITE, 14);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new TaskTableRenderer());

        int[] widths = { 40, 110, 280, 65, 65 };
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JScrollPane scroll = new JScrollPane(table);
        Theme.styleScrollPane(scroll);
        JPanel corner = new JPanel();
        corner.setBackground(Theme.SECONDARY);
        scroll.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);

        JPanel listPanel = Theme.createRoundedPanel(new BorderLayout(10, 15));
        listPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        listPanel.add(Theme.createLabel("Available Challenges", 21, Theme.WHITE), BorderLayout.NORTH);
        listPanel.add(scroll, BorderLayout.CENTER);

        panel.add(listPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createStatCard(String title, JLabel value) {
        JPanel card = Theme.createRoundedPanel(new BorderLayout(5, 5));
        card.setBorder(new EmptyBorder(15, 20, 15, 20));
        card.add(Theme.createLabel(title, 15, Theme.GRAY), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setBackground(Theme.BACKGROUND);

        editButton = Theme.createButton("Edit Task", Theme.SECONDARY);
        deleteButton = Theme.createButton("Delete Task", Theme.DARK_RED);
        defaultButton = Theme.createButton("Add Examples", Theme.SECONDARY);
        startButton = Theme.createButton("Start Server", Theme.PURPLE);

        editButton.addActionListener(e -> editTask());
        deleteButton.addActionListener(e -> deleteTask());
        defaultButton.setPreferredSize(new Dimension(200, 43));
        defaultButton.setToolTipText("Adds missing questions from the " + TaskManager.EXAMPLE_COUNT
                + " built-in examples. Keeps your own questions.");
        defaultButton.addActionListener(e -> loadDefaultTasks());
        startButton.addActionListener(e -> {
            if (serverRunning) {
                stopServer();
            } else {
                startServer();
            }
        });

        footer.add(editButton);
        footer.add(deleteButton);
        footer.add(defaultButton);
        footer.add(startButton);
        return footer;
    }

    private void updatePlayers() {
        String names = String.join(", ", players.values());
        onlineLabel.setText(players.size() + (names.isEmpty() ? "" : "   " + names));
        onlineLabel.setToolTipText(names);
        onlineLabel.setFont(onlineLabel.getFont().deriveFont(names.isEmpty() ? 24f : 16f));
    }

    // ===================== DETYRAT =====================

    private void addTask() {
        try {
            int points = Integer.parseInt(pointsField.getText().trim());
            int time = Integer.parseInt(timeField.getText().trim());

            // TaskManager i kontrollon fushat bosh, numrat negative dhe "TIMEOUT".
            taskManager.addTask(categoryField.getText().trim(), questionField.getText().trim(), points,
                    time, answerField.getText().trim());

            refreshTable();
            clearFields();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Points and time must be numbers.");
        } catch (IllegalArgumentException | UncheckedIOException e) {
            JOptionPane.showMessageDialog(this, "Could not add task: " + e.getMessage());
        }
    }

    private void editTask() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a task to edit.");
            return;
        }

        int id = (int) tableModel.getValueAt(row, 0);

        JTextField category = new JTextField(tableModel.getValueAt(row, 1).toString());
        JTextField question = new JTextField(tableModel.getValueAt(row, 2).toString());
        JTextField answer = new JTextField(taskManager.getCorrectAnswer(id));
        JTextField points = new JTextField(tableModel.getValueAt(row, 3).toString());
        JTextField time = new JTextField(tableModel.getValueAt(row, 4).toString().replace(" s", ""));

        Object[] fields = { "Category:", category, "Question:", question, "Correct Answer:", answer,
                "Points:", points, "Time Limit:", time };

        int option = JOptionPane.showConfirmDialog(this, fields, "Edit Challenge",
                JOptionPane.OK_CANCEL_OPTION);
        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            taskManager.updateTask(id, category.getText().trim(), question.getText().trim(),
                    Integer.parseInt(points.getText().trim()), Integer.parseInt(time.getText().trim()),
                    answer.getText().trim());
            refreshTable();
            JOptionPane.showMessageDialog(this, "Task updated successfully!");
        } catch (IllegalArgumentException | UncheckedIOException e) {
            JOptionPane.showMessageDialog(this, "Could not update task: " + e.getMessage());
        }
    }

    private void deleteTask() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a task to delete.");
            return;
        }

        int id = (int) tableModel.getValueAt(row, 0);
        int option = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this task?",
                "Delete Challenge", JOptionPane.YES_NO_OPTION);
        if (option != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            taskManager.deleteTask(id);
            refreshTable();
            JOptionPane.showMessageDialog(this, "Task deleted successfully!");
        } catch (UncheckedIOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }

    private void loadDefaultTasks() {
        if (!new common.GameDialog(this, "Add sample questions?",
                "Add the missing sample questions to your list.")
                .ask("Add examples", false))
            return;
        try {
            taskManager.loadDefaultTasks();
        } catch (UncheckedIOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
        refreshTable();
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        int totalPoints = 0;

        for (Task task : taskManager.getTasks()) {
            tableModel.addRow(new Object[] { task.getId(), task.getType(), task.getContent(),
                    task.getPoints(), task.getTimeLimit() + " s" });
            totalPoints += task.getPoints();
        }

        totalTasksLabel.setText(String.valueOf(tableModel.getRowCount()));
        totalPointsLabel.setText(String.valueOf(totalPoints));
        defaultButton.setEnabled(!serverRunning && !taskManager.hasAllExamples());
    }

    private void clearFields() {
        categoryField.setText("");
        questionField.setText("");
        answerField.setText("");
        pointsField.setText("");
        timeField.setText("");
        categoryField.requestFocusInWindow();
    }

    // ===================== SERVERI =====================

    private void startServer() {
        if (taskManager.getTasks().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please add at least one challenge.");
            return;
        }

        common.GameDialog dialog = new common.GameDialog(this, "Create a game",
                "On one laptop, use localhost. On a network, enter the host IP.");
        JTextField gameNameField = dialog.field("Game name", "");
        JTextField coordinatorField = dialog.field("Coordinator IP (optional)", "");
        JTextField scoreField = dialog.field("Score Server IP", "localhost");
        JCheckBox auto = new JCheckBox("Find Score Server through Coordinator");
        auto.setOpaque(false);
        auto.setForeground(Theme.LAVENDER);
        auto.addActionListener(e -> scoreField.setEnabled(!auto.isSelected()));
        dialog.add(auto);
        JCheckBox random = new JCheckBox("Shuffle questions once for all players");
        random.setOpaque(false);
        random.setForeground(Theme.LAVENDER);
        dialog.add(random);
        if (!dialog.ask("Start Server", false))
            return;
        if (auto.isSelected())
            scoreField.setText("");
        shuffle = random.isSelected();
        seed = System.nanoTime();
        String gameName = gameNameField.getText().trim();
        String coordinatorIp = coordinatorField.getText().trim();
        String scoreServerAddress = scoreField.getText().trim();

        if (gameName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a game name.");
            return;
        }
        if (gameName.contains("|") || gameName.contains("::")) {
            JOptionPane.showMessageDialog(this, "Please choose another game name.");
            return;
        }

        // Nese IP e Score Server-it mungon, e pyesim Coordinator-in.
        if (scoreServerAddress.isEmpty()) {
            if (coordinatorIp.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Enter the Score Server IP or the Coordinator IP.");
                return;
            }
            scoreServerAddress = CoordinatorClient.find(coordinatorIp, "SCORE");
            if (scoreServerAddress == null) {
                JOptionPane.showMessageDialog(this, "The Coordinator could not find the Score Service.");
                return;
            }
        }

        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss.SSS"));
        String gameId = gameName + "::" + date;

        ServerSocket server;
        try {
            server = new ServerSocket(Config.TASK_PORT);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not start server: " + e.getMessage());
            return;
        }

        serverSocket = server;
        serverRunning = true;
        setServerOnline(gameName);
        System.out.println("Task Server started on port " + Config.TASK_PORT + " | Game: " + gameName
                + " | Score Server: " + scoreServerAddress);

        // Regjistrohemi te Coordinator-i qe lojtaret te na gjejne.
        if (!coordinatorIp.isEmpty() && CoordinatorClient.register(coordinatorIp, "TASK", gameName)) {
            CoordinatorClient.broadcast("New game started: " + gameName);
        }

        // Thread-i qe pranon lojtaret, qe GUI te mos bllokohet
        String scoreAddress = scoreServerAddress;
        new Thread(() -> acceptPlayers(server, gameId, scoreAddress)).start();
    }

    // Pret lojtare te rinj dhe per secilin hap nje thread te ri.
    private boolean shuffle;
    private long seed;

    private void acceptPlayers(ServerSocket server, String gameId, String scoreServerAddress) {
        try {
            while (!server.isClosed()) {
                Socket client = server.accept();
                connectedClients.add(client);
                new Thread(() -> handlePlayer(client, gameId, scoreServerAddress)).start();
            }
        } catch (IOException e) {
            // Kur e ndalim serverin, accept() hedh exception. Ky nuk eshte gabim.
            if (!server.isClosed()) {
                System.out.println("Server error: " + e.getMessage());
                SwingUtilities.invokeLater(() -> {
                    if (serverSocket == server) {
                        closeServer();
                        JOptionPane.showMessageDialog(this, "Server error: " + e.getMessage());
                    }
                });
            }
        }
    }

    // Punon ne thread-in e lojtarit.
    private void handlePlayer(Socket client, String gameId, String scoreServerAddress) {
        ClientHandler handler = new ClientHandler(client, taskManager, gameId, scoreServerAddress);

        // Kur lojtari hyn, e shtojme ne listen "online" (ne thread-in e GUI-se).
        if (shuffle)
            handler.shuffle(seed);
        handler.setOnJoin(name -> SwingUtilities.invokeLater(() -> {
            if (serverRunning) {
                players.put(client, name);
                updatePlayers();
            }
        }));

        try {
            handler.run();
        } finally {
            connectedClients.remove(client);
            SwingUtilities.invokeLater(() -> {
                players.remove(client);
                updatePlayers();
            });
        }
    }

    private void stopServer() {
        common.GameDialog dialog = new common.GameDialog(this, "Stop this game?",
                "Connected players will be disconnected. Unfinished scores will be lost.");
        dialog.add(Theme.createLabel("Active players: " + players.size(), 17, Theme.GOLD));
        if (dialog.ask("Stop Server", true)) {
            closeServer();
        }
    }

    private void closeServer() {
        serverRunning = false;
        CoordinatorClient.unregister();

        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.out.println("Error closing server: " + e.getMessage());
        }

        // Mbyllim lidhjet e te gjithe lojtareve
        for (Socket client : connectedClients) {
            try {
                client.close();
            } catch (IOException e) {
                System.out.println("Error closing client: " + e.getMessage());
            }
        }
        connectedClients.clear();
        players.clear();
        updatePlayers();

        setServerOffline();
        System.out.println("Server stopped.");
    }

    private void setServerOnline(String gameName) {
        statusLabel.setText("● ONLINE | " + gameName);
        statusLabel.setForeground(Theme.GREEN);
        startButton.setText("Stop Server");
        startButton.setBackground(Theme.DARK_RED);
        setEditingEnabled(false);
    }

    private void setServerOffline() {
        statusLabel.setText("SERVER OFFLINE");
        statusLabel.setForeground(Theme.RED);
        startButton.setText("Start Server");
        startButton.setBackground(Theme.PURPLE);
        setEditingEnabled(true);
    }

    // Detyrat nuk mund te ndryshohen gjate lojes.
    private void setEditingEnabled(boolean enabled) {
        addButton.setEnabled(enabled);
        editButton.setEnabled(enabled);
        deleteButton.setEnabled(enabled);
        defaultButton.setEnabled(enabled && !taskManager.hasAllExamples());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TaskGUI().setVisible(true));
    }
}
