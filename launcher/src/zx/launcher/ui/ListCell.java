package zx.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Fila de lista con esquinas redondeadas (título + subtítulo). */
final class ListCell extends JPanel {
    private final JLabel title = new JLabel(), sub = new JLabel();
    private boolean sel;

    ListCell() {
        super(new GridLayout(2, 1));
        setOpaque(false);
        setBorder(new EmptyBorder(8, 16, 8, 16));
        title.setFont(Theme.font(14, Font.BOLD));
        sub.setFont(Theme.font(12, Font.PLAIN));
        add(title);
        add(sub);
    }

    ListCell set(String t, String s, boolean selected) {
        title.setText(t);
        sub.setText(s);
        sel = selected;
        title.setForeground(sel ? Theme.ON_ACCENT_CONT : Theme.TEXT);
        sub.setForeground(sel ? Theme.ON_ACCENT_CONT : Theme.SUB);
        return this;
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        G.fill(g, sel ? Theme.ACCENT_CONT : Theme.CARD_HI, 2, 2, getWidth() - 4, getHeight() - 4, 20);
        g.dispose();
    }
}
