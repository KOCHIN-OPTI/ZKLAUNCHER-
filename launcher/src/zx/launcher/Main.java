package zx.launcher;

import zx.launcher.ui.App;
import zx.launcher.ui.MainWindow;
import zx.launcher.ui.Theme;

import javax.swing.*;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        final App app = new App(); // también decide la paleta (tema y color)
        applyLaf(app.st.getString("theme", "dark"));
        SwingUtilities.invokeLater(() -> new MainWindow(app).setVisible(true));
    }

    /** Oscuro: FlatLaf si está en lib/, si no Nimbus con los colores del tema. Claro: estilo nativo (Aero en Windows 7/8). */
    static void applyLaf(String theme) {
        try {
            if ("light".equals(theme) || "system".equals(theme)) {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                return;
            }
            try {
                Class.forName("com.formdev.flatlaf.FlatDarkLaf").getMethod("setup").invoke(null);
                return;
            } catch (Throwable ignored) {
                // FlatLaf no está: se usa Nimbus
            }
            UIManager.put("control", Theme.CARD);
            UIManager.put("info", Theme.CARD_HI);
            UIManager.put("nimbusBase", Theme.SIDE);
            UIManager.put("nimbusLightBackground", Theme.CARD_HI);
            UIManager.put("text", Theme.TEXT);
            UIManager.put("nimbusSelectionBackground", Theme.ACCENT_CONT);
            UIManager.put("nimbusFocus", Theme.ACCENT);
            UIManager.put("nimbusDisabledText", Theme.SUB);
            UIManager.put("nimbusOrange", Theme.ACCENT);
            for (UIManager.LookAndFeelInfo i : UIManager.getInstalledLookAndFeels())
                if ("Nimbus".equals(i.getName())) { UIManager.setLookAndFeel(i.getClassName()); return; }
        } catch (Exception ignored) {
            // se queda el estilo por defecto
        }
    }
}
