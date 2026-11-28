package zx.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Chip de selección (filtros): con borde cuando no está elegido, tonal y con ✓ cuando sí. */
final class Chip extends JToggleButton {
    Chip(String text) {
        super(text);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setFont(Theme.font(13, Font.BOLD));
        setBorder(new EmptyBorder(9, 18, 9, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width + 22, d.height);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        int w = getWidth(), h = getHeight(), r = h / 2;
        boolean sel = isSelected();
        if (sel) G.fill(g, Theme.SEC_CONT, 0, 0, w, h, r);
        else {
            if (getModel().isRollover()) G.fill(g, Theme.CARD, 0, 0, w, h, r);
            G.stroke(g, Theme.BORDER, 0, 0, w, h, r, 1.2f);
        }
        Color fg = sel ? Theme.ON_SEC_CONT : Theme.TEXT;
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(getText());
        int x = sel ? (w - tw - 22) / 2 + 22 : (w - tw) / 2;
        if (sel) Icons.draw(g, "check", x - 12, h / 2, 16, fg);
        g.setColor(fg);
        g.drawString(getText(), x, (h + fm.getAscent() - fm.getDescent()) / 2);
        g.dispose();
    }
}
