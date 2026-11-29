package zx.launcher.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/** Fila del menú de cuentas (Material 3): avatar o icono, título, subtítulo y marca de la cuenta activa. */
final class MenuRow extends JComponent {
    private final String icon, title, sub;
    private final boolean danger;
    private BufferedImage head;
    private boolean checked, hover;

    MenuRow(String icon, String title, String sub, boolean danger, final Runnable action) {
        this.icon = icon; this.title = title; this.sub = sub; this.danger = danger;
        setPreferredSize(new Dimension(300, sub == null ? 48 : 60));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, sub == null ? 48 : 60));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
            @Override public void mouseReleased(MouseEvent e) { if (contains(e.getPoint())) action.run(); }
        });
    }

    MenuRow head(BufferedImage h) { head = h; repaint(); return this; }
    MenuRow checked(boolean c) { checked = c; return this; }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        int w = getWidth(), h = getHeight();
        if (hover || checked) G.fill(g, checked ? Theme.SEC_CONT : Theme.HOVER, 0, 0, w, h, 18);
        Color fg = danger ? Theme.DANGER : checked ? Theme.ON_SEC_CONT : Theme.TEXT;
        int x = 14;
        if (icon == null) {
            int s = 38, y = (h - s) / 2;
            Graphics2D gi = (Graphics2D) g.create();
            gi.clip(new RoundRectangle2D.Float(x, y, s, s, 22, 22));
            gi.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            if (head != null) gi.drawImage(head, x, y, s, s, null);
            gi.dispose();
            x += s + 12;
        } else {
            Icons.draw(g, icon, x + 11, h / 2, 22, danger ? Theme.DANGER : Theme.ACCENT);
            x += 36;
        }
        g.setFont(Theme.font(14, Font.BOLD));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(fg);
        if (sub == null) g.drawString(title, x, (h + fm.getAscent() - fm.getDescent()) / 2);
        else {
            g.drawString(title, x, h / 2 - 3);
            g.setFont(Theme.font(12, Font.PLAIN));
            g.setColor(checked ? Theme.ON_SEC_CONT : Theme.SUB);
            g.drawString(sub, x, h / 2 + 15);
        }
        if (checked) Icons.draw(g, "check", w - 26, h / 2, 18, Theme.ON_SEC_CONT);
        g.dispose();
    }
}
