package zx.launcher.ui;

import zx.launcher.core.Version;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

public final class MainWindow extends JFrame {
    public MainWindow(final App app) {
        super("ZXLauncher " + Version.current());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(icon());
        setContentPane(new MainPanel(app));
        setSize(1100, 720);
        setMinimumSize(new Dimension(860, 600));
        setLocationRelativeTo(null);
        if (app.st.getBool("autoUpdate", true) && !"dev".equals(Version.current()))
            SwingUtilities.invokeLater(() -> UpdateFlow.check(app, this, true));
    }

    /** Icono de la ventana: cuadrado redondeado con una Z de bloques. */
    private static Image icon() {
        BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = G.aa(im.getGraphics());
        G.fill(g, Theme.ACCENT, 0, 0, 64, 64, 18);
        g.setColor(Theme.ON_ACCENT);
        g.fillRect(17, 16, 30, 7);
        g.fillRect(36, 23, 7, 7);
        g.fillRect(29, 30, 7, 7);
        g.fillRect(22, 37, 7, 7);
        g.fillRect(17, 44, 30, 7);
        g.dispose();
        return im;
    }
}
