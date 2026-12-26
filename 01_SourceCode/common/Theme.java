package common;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

// Ngjyrat dhe komponentet e perbashketa te dizajnit (vjollce) per te tre GUI-te.
public class Theme {
    public static final Color BACKGROUND = new Color(24, 15, 38);
    public static final Color PANEL = new Color(42, 27, 61);
    public static final Color PURPLE = new Color(124, 58, 237);
    public static final Color LAVENDER = new Color(196, 181, 253);
    public static final Color WHITE = new Color(250, 248, 255);
    public static final Color GRAY = new Color(200, 185, 220);
    public static final Color GOLD = new Color(251, 191, 36);
    public static final Color GREEN = new Color(74, 222, 128);
    public static final Color RED = new Color(248, 113, 113);
    public static final Color BORDER = new Color(100, 73, 130);
    public static final Color SECONDARY = new Color(65, 42, 88);
    public static final Color ROW_ALT = new Color(49, 32, 69); // rreshtat cift ne tabela
    public static final Color DARK_RED = new Color(159, 40, 72); // butonat Delete / Stop

    public static JLabel createLabel(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, size));
        label.setForeground(color);
        return label;
    }

    // Buton me kende te rrumbullakta.
    public static JButton createButton(String text, Color color) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color buttonColor = getBackground();
                if (!isEnabled()) {
                    buttonColor = new Color(64, 47, 79);
                } else if (getModel().isPressed()) {
                    buttonColor = buttonColor.darker();
                } else if (getModel().isRollover()) {
                    buttonColor = buttonColor.brighter();
                }

                g2.setColor(buttonColor);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);

                if (hasFocus()) {
                    g2.setColor(LAVENDER);
                    g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 16, 16);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };

        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setBackground(color);
        button.setForeground(WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setRolloverEnabled(true);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(175, 43));
        return button;
    }

    public static JTextField createTextField() {
        JTextField field = new JTextField();
        field.setBackground(BACKGROUND);
        field.setForeground(WHITE);
        field.setCaretColor(WHITE);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(8, 12, 8, 12)));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return field;
    }

    // Panel me kende te rrumbullakta.
    public static JPanel createRoundedPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBackground(PANEL);
        return panel;
    }

    // Karte e vogel me titull dhe vlere (p.sh. "TOTAL POINTS" / "45").
    public static JPanel createStatCard(String title, JLabel value) {
        JPanel card = createRoundedPanel(new BorderLayout(5, 10));
        card.setBorder(new EmptyBorder(20, 25, 20, 25));
        card.add(createLabel(title, 14, GRAY), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    // Scrollbar i holle vjollce, pa shigjeta.
    public static void styleScrollPane(JScrollPane scroll) {
        scroll.getVerticalScrollBar().setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                thumbColor = PURPLE;
                trackColor = PANEL;
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return emptyButton();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return emptyButton();
            }
        });
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(9, 0));
        scroll.getVerticalScrollBar().setUnitIncrement(15);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(PANEL);
    }

    private static JButton emptyButton() {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        return button;
    }

    // Modeli i tabeles ku perdoruesi nuk mund t'i ndryshoje qelizat.
    public static DefaultTableModel createTableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // Stili i perbashket i tabelave. Titujt e kolonave e marrin fontin nga tabela.
    public static void styleTable(JTable table, int rowHeight, int headerHeight, Color headerColor,
            int fontSize) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, fontSize));
        table.setBackground(PANEL);
        table.setForeground(WHITE);
        table.setRowHeight(rowHeight);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(PURPLE);
        table.setSelectionForeground(WHITE);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, headerHeight));

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer();
        headerRenderer.setBackground(SECONDARY);
        headerRenderer.setForeground(headerColor);
        headerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        headerRenderer.setBorder(new EmptyBorder(10, 10, 10, 10));
        header.setDefaultRenderer(headerRenderer);
    }

    // Ngjyra e vendit ne renditje: ari, argjend, bronz.
    public static Color rankColor(int row) {
        if (row == 0) {
            return GOLD;
        } else if (row == 1) {
            return new Color(203, 213, 225);
        } else if (row == 2) {
            return new Color(205, 145, 90);
        }
        return WHITE;
    }

    public static ImageIcon logo(int size) {
        java.net.URL path = Theme.class.getResource("/common/logo.png");
        if (path == null) {
            return new ImageIcon();
        }
        Image image = new ImageIcon(path).getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(image);
    }
}
