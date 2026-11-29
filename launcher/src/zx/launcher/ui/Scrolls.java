package zx.launcher.ui;

import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;

/** Estilo común de las áreas con desplazamiento: sin bordes, barra fina redondeada y sin «fantasmas» al desplazar. */
final class Scrolls {
    private Scrolls() {}

    static JScrollPane style(JScrollPane sp) {
        sp.setBorder(null);
        sp.setViewportBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        // Con fondos transparentes, el desplazamiento por «blit» deja restos dibujados: se usa el modo simple.
        sp.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        for (JScrollBar b : new JScrollBar[]{sp.getVerticalScrollBar(), sp.getHorizontalScrollBar()}) {
            b.setUI(new Bar());
            b.setOpaque(false);
            b.setUnitIncrement(20);
        }
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 12));
        return sp;
    }

    private static final class Bar extends BasicScrollBarUI {
        private static JButton none() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }
        @Override protected JButton createDecreaseButton(int o) { return none(); }
        @Override protected JButton createIncreaseButton(int o) { return none(); }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
        @Override protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty() || !c.isEnabled()) return;
            Graphics2D g = G.aa(g0);
            Color t = Theme.BORDER;
            g.setColor(isThumbRollover() || isDragging ? Theme.SUB : t);
            int pad = 3;
            if (scrollbar.getOrientation() == Adjustable.VERTICAL) g.fillRoundRect(r.x + pad, r.y + 2, r.width - pad * 2, r.height - 4, r.width, r.width);
            else g.fillRoundRect(r.x + 2, r.y + pad, r.width - 4, r.height - pad * 2, r.height, r.height);
            g.dispose();
        }
    }
}
