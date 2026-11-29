package zx.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Botón Material 3 en forma de píldora: relleno, tonal, con borde o de texto. */
final class FlatButton extends JButton {
    enum Kind { FILLED, TONAL, OUTLINED, TEXT }

    private final Kind kind;
    private String icon;
    private boolean danger;

    FlatButton(String text, boolean accent) { this(text, accent ? Kind.FILLED : Kind.TONAL); }

    FlatButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setFont(Theme.font(13, Font.BOLD));
        setBorder(new EmptyBorder(11, 24, 11, 24));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    FlatButton icon(String name) { icon = name == null || name.isEmpty() ? null : name; return this; }

    void setDanger(boolean d) { danger = d; repaint(); }

    @Override public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return icon == null ? d : new Dimension(d.width + 28, d.height);
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        boolean en = isEnabled();
        ButtonModel m = getModel();
        boolean hover = en && m.isRollover();
        int w = getWidth(), h = getHeight(), r = h / 2;
        Color bg, fg;
        switch (kind) {
            case FILLED: bg = !en ? Theme.CARD_HI : hover ? Theme.ACCENT_HOVER : Theme.ACCENT; fg = en ? Theme.ON_ACCENT : Theme.SUB; break;
            case TONAL: bg = !en ? Theme.CARD_HI : hover ? Theme.ACCENT_CONT : Theme.SEC_CONT; fg = en ? Theme.ON_SEC_CONT : Theme.SUB; break;
            case OUTLINED: bg = hover ? Theme.CARD : null; fg = en ? Theme.ACCENT : Theme.SUB; break;
            default: bg = hover ? Theme.CARD : null; fg = en ? Theme.ACCENT : Theme.SUB; break;
        }
        if (danger && en) { bg = hover ? Theme.ERR_CONT.brighter() : Theme.ERR_CONT; fg = Theme.ON_ERR_CONT; }
        if (bg != null) G.fill(g, m.isPressed() && en ? bg.darker() : bg, 0, 0, w, h, r);
        if (kind == Kind.OUTLINED) G.stroke(g, Theme.BORDER, 0, 0, w, h, r, 1.5f);
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(getText()), iw = icon != null ? 26 : 0;
        int x = (w - tw - iw) / 2;
        if (icon != null) Icons.draw(g, icon, x + 10, h / 2, 20, fg);
        g.setColor(fg);
        g.drawString(getText(), x + iw, (h + fm.getAscent() - fm.getDescent()) / 2);
        g.dispose();
    }
}
