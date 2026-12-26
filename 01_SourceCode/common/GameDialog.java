package common;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class GameDialog {
    private final JDialog window;
    private final JPanel body = new JPanel();
    private boolean accepted;

    public GameDialog(Window owner, String title, String hint) {
        window = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        window.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        window.setIconImage(Theme.logo(64).getImage());
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Theme.BACKGROUND);
        body.setBorder(new EmptyBorder(22, 26, 22, 26));
        window.setContentPane(body);
        JLabel heading = Theme.createLabel(title, 22, Theme.LAVENDER);
        heading.setIcon(Theme.logo(48));
        heading.setIconTextGap(12);
        add(heading);
        add(Theme.createLabel(hint, 14, Theme.GRAY));
    }

    public void add(JComponent item) {
        item.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(item);
        body.add(Box.createVerticalStrut(10));
    }

    public JTextField field(String label, String value) {
        add(Theme.createLabel(label, 15, Theme.WHITE));
        JTextField field = Theme.createTextField();
        field.setPreferredSize(new Dimension(420, 38));
        field.setText(value);
        add(field);
        return field;
    }

    public boolean ask(String action, boolean danger) {
        JPanel buttons = new JPanel(new GridLayout(1, 2, 12, 0));
        buttons.setOpaque(false);
        JButton cancel = Theme.createButton("Cancel", Theme.SECONDARY);
        JButton ok = Theme.createButton(action, danger ? Theme.DARK_RED : Theme.PURPLE);
        buttons.add(cancel);
        buttons.add(ok);
        add(buttons);
        cancel.addActionListener(e -> window.dispose());
        ok.addActionListener(e -> {
            accepted = true;
            window.dispose();
        });
        window.getRootPane().setDefaultButton(danger ? cancel : ok);
        window.getRootPane().registerKeyboardAction(e -> window.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        window.pack();
        window.setLocationRelativeTo(window.getOwner());
        window.setVisible(true);
        return accepted;
    }
}
