package zx.launcher.ui;

import javax.swing.*;
import java.awt.*;

/** Panel con fondo de esquinas redondeadas (las «tarjetas» de Material 3). */
class RoundPanel extends JPanel {
    private Color fill;
    private final int radius;

    RoundPanel(LayoutManager lm, Color fill, int radius) {
        super(lm);
        this.fill = fill;
        this.radius = radius;
        setOpaque(false);
    }

    void setFill(Color c) { fill = c; repaint(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        G.fill(g, fill, 0, 0, getWidth(), getHeight(), radius);
        g.dispose();
        super.paintComponent(g0);
    }
}
