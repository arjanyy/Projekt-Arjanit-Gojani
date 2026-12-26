package taskservice;

import common.Theme;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;

// Pamja e qelizave ne tabelen e detyrave (ngjyra sipas kategorise, piket me ngjyre ari).
public class TaskTableRenderer extends DefaultTableCellRenderer {
    private static final Font NORMAL = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font BOLD = new Font("Segoe UI", Font.BOLD, 14);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
            boolean hasFocus, int row, int column) {
        super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

        setBorder(new EmptyBorder(0, 10, 0, 10));
        setFont(NORMAL);

        // Kolona 2 eshte pyetja: e rreshtojme majtas dhe e tregojme te plote kur kalon mausi.
        boolean questionColumn = column == 2;
        setHorizontalAlignment(questionColumn ? SwingConstants.LEFT : SwingConstants.CENTER);
        setToolTipText(questionColumn && value != null ? value.toString() : null);

        if (isSelected) {
            setBackground(Theme.PURPLE);
            setForeground(Theme.WHITE);
            return this;
        }

        setBackground(row % 2 == 0 ? Theme.PANEL : Theme.ROW_ALT);
        setForeground(Theme.WHITE);

        if (column == 1 && value != null) {
            setFont(BOLD);
            setForeground(categoryColor(value.toString()));
        }
        if (column == 3) {
            setFont(BOLD);
            setForeground(Theme.GOLD);
        }
        return this;
    }

    private Color categoryColor(String category) {
        switch (category.toLowerCase()) {
        case "java":
            return new Color(251, 146, 60);
        case "logic":
            return Theme.GREEN;
        case "algorithms":
            return new Color(244, 114, 182);
        case "binary":
            return new Color(103, 232, 249);
        default:
            return Theme.LAVENDER; // mathematics dhe te tjerat
        }
    }
}
