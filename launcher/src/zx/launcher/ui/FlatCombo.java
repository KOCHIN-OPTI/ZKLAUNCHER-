package zx.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.*;

/** Lista desplegable redondeada con los colores del tema. */
final class FlatCombo<T> extends JComboBox<T> {
    FlatCombo() { init(); }

    FlatCombo(T[] items) {
        super(items);
        init();
    }

    private void init() {
        setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton() {
                    @Override protected void paintComponent(Graphics g0) {
                        Graphics2D g = G.aa(g0);
                        g.setColor(Theme.SUB);
                        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        int cx = getWidth() / 2, cy = getHeight() / 2;
                        g.drawLine(cx - 5, cy - 2, cx, cy + 3);
                        g.drawLine(cx, cy + 3, cx + 5, cy - 2);
                        g.dispose();
                    }
                };
                b.setBorder(new EmptyBorder(0, 10, 0, 14));
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                b.setOpaque(false);
                return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle r, boolean hasFocus) { }
        });
        setOpaque(false);
        setBackground(Theme.CARD_HI);
        setForeground(Theme.TEXT);
        setBorder(new EmptyBorder(2, 8, 2, 0));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foc) {
                JLabel c = (JLabel) super.getListCellRendererComponent(l, v, i, sel, foc);
                c.setOpaque(true);
                c.setBackground(sel && i >= 0 ? Theme.ACCENT_CONT : Theme.CARD_HI);
                c.setForeground(sel && i >= 0 ? Theme.ON_ACCENT_CONT : Theme.TEXT);
                c.setBorder(new EmptyBorder(8, 12, 8, 12));
                return c;
            }
        });
    }

    @Override public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width, Math.max(d.height, 44));
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        G.fill(g, Theme.CARD_HI, 0, 0, getWidth(), getHeight(), 16);
        g.dispose();
        super.paintComponent(g0);
    }
}
