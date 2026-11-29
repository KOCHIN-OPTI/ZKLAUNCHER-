package zx.launcher.ui;

import java.awt.*;

/** Ayudas de dibujo. */
final class G {
    private G() {}

    static Graphics2D aa(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    static void fill(Graphics2D g, Color c, int x, int y, int w, int h, int r) {
        g.setColor(c);
        g.fillRoundRect(x, y, w, h, r * 2, r * 2);
    }

    static void stroke(Graphics2D g, Color c, int x, int y, int w, int h, int r, float width) {
        g.setColor(c);
        g.setStroke(new BasicStroke(width));
        g.drawRoundRect(x, y, w - 1, h - 1, r * 2, r * 2);
        g.setStroke(new BasicStroke(1f));
    }
}
