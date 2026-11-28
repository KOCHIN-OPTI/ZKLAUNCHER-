package zx.launcher.ui;

import javax.swing.*;
import java.awt.*;

/** Barra de progreso fina y redondeada. */
final class M3Progress extends JComponent {
    private int value;

    M3Progress() { setPreferredSize(new Dimension(10, 8)); setOpaque(false); }

    void setValue(int v) { value = Math.max(0, Math.min(1000, v)); repaint(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        int w = getWidth(), h = getHeight();
        G.fill(g, Theme.CARD_HI, 0, 0, w, h, h / 2);
        if (value > 0) G.fill(g, Theme.ACCENT, 0, 0, Math.max(h, w * value / 1000), h, h / 2);
        g.dispose();
    }
}
