package scoreservice;

import common.Theme;
import java.awt.*;
import java.util.ArrayList;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// Dritarja e Score Service: tregon renditjen e lojtareve per secilen loje.
public class ScoreGUI extends JFrame {
    private ScoreImplementation scoreService;

    private JLabel statusLabel;
    private JLabel totalPlayersLabel;
    private JLabel topPlayerLabel;
    private JLabel bestScoreLabel;

    private DefaultTableModel tableModel;
    private JComboBox<String> gameSelector;

    public ScoreGUI(String thisComputerIp, String coordinatorIp) {
        setTitle("Task Battle - Leaderboard");
        setIconImage(Theme.logo(64).getImage());
        setSize(950, 650);
        setMinimumSize(new Dimension(750, 500));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel mainPanel = new JPanel(new BorderLayout(20, 25));
        mainPanel.setBackground(Theme.BACKGROUND);
        mainPanel.setBorder(new EmptyBorder(30, 35, 25, 35));
        setContentPane(mainPanel);

        mainPanel.add(createHeader(), BorderLayout.NORTH);
        mainPanel.add(createContent(), BorderLayout.CENTER);
        mainPanel.add(createFooter(), BorderLayout.SOUTH);

        startRMIServer(thisComputerIp, coordinatorIp);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.BACKGROUND);

        JLabel title = Theme.createLabel("TASK BATTLE", 32, Theme.LAVENDER);

        title.setIcon(Theme.logo(52));
        title.setIconTextGap(12);
        JLabel subtitle = new JLabel("Live Leaderboard | Player Rankings");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        subtitle.setForeground(Theme.GRAY);

        statusLabel = Theme.createLabel("●  RMI OFFLINE", 14, Theme.RED);
        statusLabel.setBorder(new EmptyBorder(6, 15, 6, 15));

        header.add(title, BorderLayout.WEST);
        header.add(statusLabel, BorderLayout.EAST);
        header.add(subtitle, BorderLayout.SOUTH);
        return header;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new BorderLayout(20, 25));
        content.setBackground(Theme.BACKGROUND);

        // Kartat me statistika
        JPanel statistics = new JPanel(new GridLayout(1, 3, 18, 0));
        statistics.setBackground(Theme.BACKGROUND);

        totalPlayersLabel = Theme.createLabel("0", 28, Theme.LAVENDER);
        topPlayerLabel = Theme.createLabel("-", 28, Theme.WHITE);
        bestScoreLabel = Theme.createLabel("0", 28, Theme.GOLD);

        statistics.add(Theme.createStatCard("TOTAL PLAYERS", totalPlayersLabel));
        statistics.add(Theme.createStatCard("TOP PLAYER", topPlayerLabel));
        statistics.add(Theme.createStatCard("BEST SCORE", bestScoreLabel));
        content.add(statistics, BorderLayout.NORTH);

        // Tabela e renditjes
        tableModel = Theme.createTableModel("Rank", "Player Name", "Points");
        JTable table = new JTable(tableModel);
        Theme.styleTable(table, 48, 45, Theme.LAVENDER, 16);
        table.setDefaultRenderer(Object.class, new RankingRenderer());

        JScrollPane scrollPane = new JScrollPane(table);
        Theme.styleScrollPane(scrollPane);
        JPanel corner = new JPanel();
        corner.setBackground(Theme.SECONDARY);
        scrollPane.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);

        JPanel leaderboardPanel = Theme.createRoundedPanel(new BorderLayout(15, 15));
        leaderboardPanel.setBorder(new EmptyBorder(25, 25, 25, 25));
        leaderboardPanel.add(Theme.createLabel("Player Rankings", 23, Theme.WHITE), BorderLayout.NORTH);
        leaderboardPanel.add(scrollPane, BorderLayout.CENTER);

        content.add(leaderboardPanel, BorderLayout.CENTER);
        return content;
    }

    // Ngjyros rreshtat e tabeles: vendi 1 ari, 2 argjend, 3 bronz.
    private static class RankingRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(new Font("Segoe UI", Font.BOLD, 16));
            setBorder(new EmptyBorder(5, 10, 5, 10));

            if (column == 0) {
                setText("#" + value);
            }
            if (column == 2) {
                setText(value + " pts");
            }

            if (isSelected) {
                setBackground(Theme.PURPLE);
                setForeground(Theme.WHITE);
            } else {
                setBackground(row % 2 == 0 ? Theme.PANEL : Theme.ROW_ALT);
                setForeground(Theme.rankColor(row));
            }
            return this;
        }
    }

    private JPanel createFooter() {
        JPanel footer = new JPanel(new BorderLayout(15, 10));
        footer.setBackground(Theme.BACKGROUND);

        gameSelector = new JComboBox<>();
        gameSelector.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        gameSelector.setMaximumRowCount(8);
        gameSelector.setBackground(Theme.PANEL);
        gameSelector.setForeground(Theme.WHITE);
        gameSelector.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        gameSelector.setPreferredSize(new Dimension(280, 40));
        gameSelector.setRenderer(new GameListRenderer());
        Object popup = gameSelector.getUI().getAccessibleChild(gameSelector, 0);
        if (popup instanceof JPopupMenu menu) {
            for (Component c : menu.getComponents())
                if (c instanceof JScrollPane pane)
                    Theme.styleScrollPane(pane);
        }
        gameSelector.addActionListener(e -> displayScores());

        footer.add(Theme.createLabel("Select Game:", 15, Theme.LAVENDER), BorderLayout.WEST);
        footer.add(gameSelector, BorderLayout.CENTER);
        JButton manage = Theme.createButton("Manage Games", Theme.SECONDARY);
        manage.addActionListener(e -> manageGames());
        footer.add(manage, BorderLayout.EAST);
        return footer;
    }

    // Shfaq emrin e lojes ne liste. gameId ka formen "emri::data".
    private static class GameListRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

            setBorder(new EmptyBorder(8, 12, 8, 12));
            setFont(new Font("Segoe UI", Font.PLAIN, 15));
            setBackground(isSelected ? Theme.PURPLE : Theme.PANEL);
            setForeground(isSelected ? Theme.WHITE : Theme.LAVENDER);

            if (value == null) {
                setText("No games available");
                return this;
            }

            String gameId = value.toString();

            if (gameId.contains("::")) {
                String gameName = gameId.split("::", 2)[0];
                String date = gameId.split("::", 2)[1];
                // Ne listen e hapur tregojme edhe daten
                setText(index >= 0 ? gameName + "  |  " + date : gameName);
                setToolTipText(date);
            } else if (gameId.matches("\\d{2}-\\d{2}-\\d{4} .*")) {
                // Lojerat nga versioni ne konsole kane vetem daten
                setText("Previous Game - " + gameId.substring(0, 16));
            } else {
                setText(gameId);
            }
            return this;
        }
    }

    private void startRMIServer(String thisComputerIp, String coordinatorIp) {
        try {
            scoreService = ScoreServer.start(thisComputerIp, coordinatorIp);

            statusLabel.setText("●  RMI ONLINE");
            statusLabel.setForeground(Theme.GREEN);

            // Cdo sekonde e rifreskojme tabelen me rezultatet e reja.
            Timer refreshTimer = new Timer(1000, e -> refreshLeaderboard());
            refreshTimer.start();
        } catch (Exception e) {
            statusLabel.setText("●  RMI OFFLINE");
            statusLabel.setForeground(Theme.RED);
            JOptionPane.showMessageDialog(this, "Could not start RMI Server: " + e.getMessage());
        }
    }

    private void manageGames() {
        if (scoreService == null)
            return;
        common.GameDialog dialog = new common.GameDialog(this, "Game history",
                "Select finished games. Deleting a game also removes its rankings.");
        JPanel rows = new JPanel(new GridLayout(0, 1));
        rows.setBackground(Theme.PANEL);
        java.util.List<String> selected = new ArrayList<>();
        for (String id : scoreService.getGames()) {
            JCheckBox box = new JCheckBox(id.replace("::", "   /   "));
            box.setBackground(Theme.PANEL);
            box.setForeground(Theme.WHITE);
            box.addActionListener(e -> {
                if (box.isSelected())
                    selected.add(id);
                else
                    selected.remove(id);
            });
            rows.add(box);
        }
        JScrollPane list = new JScrollPane(rows);
        list.setPreferredSize(new Dimension(460, 220));
        Theme.styleScrollPane(list);
        dialog.add(list);
        if (!dialog.ask("Review selection", false) || selected.isEmpty())
            return;
        common.GameDialog confirm = new common.GameDialog(this,
                "Delete " + selected.size() + " game(s)?",
                "Later scores for these games will also be rejected. Questions stay unchanged.");
        if (!confirm.ask("Delete games", true))
            return;
        try {
            scoreService.deleteGames(selected);
            gameSelector.removeAllItems();
            refreshLeaderboard();
        } catch (java.io.IOException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage());
        }
    }

    private void refreshLeaderboard() {
        if (scoreService == null) {
            return;
        }

        // Nese ka lojera te reja, i shtojme ne liste dhe zgjedhim te fundit.
        ArrayList<String> games = scoreService.getGames();
        int currentCount = gameSelector.getItemCount();

        if (games.size() > currentCount) {
            for (int i = currentCount; i < games.size(); i++) {
                gameSelector.addItem(games.get(i));
            }
            gameSelector.setSelectedIndex(games.size() - 1);
        }

        displayScores();
    }

    private void displayScores() {
        if (scoreService == null) {
            return;
        }

        String selectedGame = (String) gameSelector.getSelectedItem();
        ArrayList<Map.Entry<String, Integer>> players = scoreService.getSortedScores(selectedGame);

        tableModel.setRowCount(0);
        int position = 1;
        for (Map.Entry<String, Integer> player : players) {
            tableModel.addRow(new Object[] { position, player.getKey(), player.getValue() });
            position++;
        }

        totalPlayersLabel.setText(String.valueOf(players.size()));

        if (players.isEmpty()) {
            topPlayerLabel.setText("-");
            bestScoreLabel.setText("0");
        } else {
            topPlayerLabel.setText(players.get(0).getKey());
            bestScoreLabel.setText(String.valueOf(players.get(0).getValue()));
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            common.GameDialog dialog = new common.GameDialog(null, "Score Service",
                    "Use localhost on one laptop, or this laptop’s IPv4 address on a network.");
            JTextField host = dialog.field("This computer’s IP", "localhost");
            JTextField coord = dialog.field("Coordinator IP (optional)", "");
            dialog.add(Theme.createLabel("Leave Coordinator IP blank for a direct connection.", 13,
                    Theme.LAVENDER));
            if (!dialog.ask("Start Leaderboard", false) || host.getText().isBlank())
                return;
            ScoreGUI window = new ScoreGUI(host.getText().trim(), coord.getText().trim());
            window.setVisible(true);
        });
    }
}
