package zx.launcher.ui;

import javax.swing.*;
import java.awt.*;

/** Paleta tipo Material 3 (roles de color tonales a partir de un tono). Oscura por defecto o clara. */
public final class Theme {
    public static boolean dark = true;
    public static String accentName = "green";
    public static final String[] ACCENTS = {"green", "purple", "blue", "teal", "orange", "pink"};
    public static final String[] ACCENT_LABELS = {"Verde", "Violeta", "Azul", "Turquesa", "Naranja", "Rosa"};

    public static Color BG, SIDE, CARD, CARD_HI, HOVER, BORDER, TEXT, SUB;
    public static Color ACCENT, ACCENT_HOVER, ON_ACCENT, ACCENT_CONT, ON_ACCENT_CONT, SEC_CONT, ON_SEC_CONT, DANGER, ERR_CONT, ON_ERR_CONT;

    static { apply(true, "green"); }

    private Theme() {}

    public static float hueOf(String n) {
        switch (n) {
            case "purple": return 0.74f;
            case "blue": return 0.58f;
            case "teal": return 0.47f;
            case "orange": return 0.07f;
            case "pink": return 0.93f;
            default: return 0.33f;
        }
    }

    private static Color c(float h, float s, float b) { return Color.getHSBColor(h, s, b); }

    public static void apply(boolean d, String accent) {
        dark = d;
        accentName = accent == null ? "green" : accent;
        float h = hueOf(accentName);
        DANGER = d ? new Color(242, 184, 181) : new Color(179, 38, 30);
        ERR_CONT = d ? new Color(140, 29, 24) : new Color(249, 222, 220);
        ON_ERR_CONT = d ? new Color(249, 222, 220) : new Color(65, 14, 11);
        if (d) {
            BG = c(h, 0.14f, 0.10f); SIDE = c(h, 0.14f, 0.12f); CARD = c(h, 0.14f, 0.16f); CARD_HI = c(h, 0.14f, 0.21f);
            HOVER = c(h, 0.14f, 0.26f); BORDER = c(h, 0.12f, 0.36f); TEXT = c(h, 0.06f, 0.93f); SUB = c(h, 0.10f, 0.74f);
            ACCENT = c(h, 0.38f, 0.84f); ACCENT_HOVER = c(h, 0.34f, 0.90f); ON_ACCENT = c(h, 0.85f, 0.17f);
            ACCENT_CONT = c(h, 0.55f, 0.34f); ON_ACCENT_CONT = c(h, 0.22f, 0.93f);
            SEC_CONT = c(h, 0.28f, 0.30f); ON_SEC_CONT = c(h, 0.12f, 0.93f);
        } else {
            BG = c(h, 0.04f, 0.99f); SIDE = c(h, 0.06f, 0.96f); CARD = c(h, 0.07f, 0.94f); CARD_HI = c(h, 0.09f, 0.91f);
            HOVER = c(h, 0.10f, 0.87f); BORDER = c(h, 0.12f, 0.74f); TEXT = c(h, 0.20f, 0.12f); SUB = c(h, 0.12f, 0.38f);
            ACCENT = c(h, 0.75f, 0.45f); ACCENT_HOVER = c(h, 0.75f, 0.52f); ON_ACCENT = Color.WHITE;
            ACCENT_CONT = c(h, 0.25f, 0.92f); ON_ACCENT_CONT = c(h, 0.85f, 0.17f);
            SEC_CONT = c(h, 0.16f, 0.88f); ON_SEC_CONT = c(h, 0.40f, 0.20f);
        }
    }

    public static Font font(float size, int style) { return new Font(Font.SANS_SERIF, style, Math.round(size)); }

    public static JLabel label(String t, float size, int style, Color c) {
        JLabel l = new JLabel(t);
        l.setFont(font(size, style));
        l.setForeground(c);
        return l;
    }

    public static JTextField field(String s, int cols) { return new RoundField(s, cols); }

    public static String hex(Color c) { return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue()); }
}
