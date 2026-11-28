package zx.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicPasswordFieldUI;
import javax.swing.plaf.basic.BasicTextFieldUI;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** Campo de texto redondeado (Material 3, relleno tonal; borde de color al enfocar). */
class RoundField extends JTextField {
    RoundField(String s, int cols) {
        super(s, cols);
        setUI(new BasicTextFieldUI());
        style(this);
    }

    static void style(final JTextField f) {
        f.setOpaque(false);
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.ACCENT);
        f.setSelectionColor(Theme.ACCENT_CONT);
        f.setSelectedTextColor(Theme.ON_ACCENT_CONT);
        f.setFont(Theme.font(13, Font.PLAIN));
        f.setBorder(new EmptyBorder(10, 16, 10, 16));
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { f.repaint(); }
            @Override public void focusLost(FocusEvent e) { f.repaint(); }
        });
    }

    static void paintBg(Graphics g0, JTextField f) {
        Graphics2D g = G.aa(g0);
        G.fill(g, Theme.CARD_HI, 0, 0, f.getWidth(), f.getHeight(), 16);
        if (f.hasFocus()) G.stroke(g, Theme.ACCENT, 0, 0, f.getWidth(), f.getHeight(), 16, 2f);
        g.dispose();
    }

    @Override protected void paintComponent(Graphics g0) {
        paintBg(g0, this);
        super.paintComponent(g0);
    }

    /** Variante para contraseñas. */
    static final class Password extends JPasswordField {
        Password(String s, int cols) {
            super(s, cols);
            setUI(new BasicPasswordFieldUI());
            style(this);
        }
        @Override protected void paintComponent(Graphics g0) {
            paintBg(g0, this);
            super.paintComponent(g0);
        }
    }
}
