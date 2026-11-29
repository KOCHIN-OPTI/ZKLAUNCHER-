package zx.launcher.ui;

import javax.swing.*;
import java.awt.*;

/** Elemento de la barra lateral: píldora con icono; la seleccionada lleva el color tonal. */
final class NavButton extends JToggleButton {
    private final String icon;

    NavButton(String icon, String label) {
        super(label);
        this.icon = icon;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setFont(Theme.font(14, Font.BOLD));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        setPreferredSize(new Dimension(200, 52));
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        int w = getWidth(), h = getHeight();
        boolean sel = isSelected();
        if (sel) G.fill(g, Theme.SEC_CONT, 0, 0, w, h, h / 2);
        else if (getModel().isRollover()) G.fill(g, Theme.CARD_HI, 0, 0, w, h, h / 2);
        Color fg = sel ? Theme.ON_SEC_CONT : Theme.SUB;
        Icons.draw(g, icon, 30, h / 2, 22, fg);
        g.setFont(getFont());
        g.setColor(fg);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(getText(), 54, (h + fm.getAscent() - fm.getDescent()) / 2);
        g.dispose();
    }
}
