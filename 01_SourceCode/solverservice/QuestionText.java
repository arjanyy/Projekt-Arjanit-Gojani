package solverservice;

import common.Theme;
import javax.swing.*;
import java.awt.*;
import java.awt.font.*;
import java.text.AttributedString;
import java.util.ArrayList;

// Mbështjell fjalët dhe zgjedh madhësinë më të madhe që hyn në kartë.
class QuestionText extends JComponent {
    private final String text;

    QuestionText(String text) {
        this.text = text.isBlank() ? " " : text;
        setToolTipText(text);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setColor(Theme.WHITE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = getWidth() - 4;
        if (width < 1) {
            g.dispose();
            return;
        }
        ArrayList<TextLayout> lines = new ArrayList<>();
        float height = 0;
        for (int size = 21; size >= 8; size--) {
            lines.clear();
            height = 0;
            AttributedString content = new AttributedString(text);
            content.addAttribute(TextAttribute.FONT, new Font("Segoe UI", Font.BOLD, size));
            LineBreakMeasurer words = new LineBreakMeasurer(content.getIterator(),
                    g.getFontRenderContext());
            while (words.getPosition() < text.length()) {
                TextLayout line = words.nextLayout(width);
                lines.add(line);
                height += line.getAscent() + line.getDescent() + 3;
            }
            if (height <= getHeight())
                break;
        }
        if (height > getHeight())
            g.scale(1, getHeight() / height);
        float y = 0;
        for (TextLayout line : lines) {
            y += line.getAscent();
            line.draw(g, 1, y);
            y += line.getDescent() + 3;
        }
        g.dispose();
    }
}
