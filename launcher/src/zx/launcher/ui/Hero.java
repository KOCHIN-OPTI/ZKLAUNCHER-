package zx.launcher.ui;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

/** Tarjeta grande de «Jugar»: tu imagen de fondo, o una escena de bloques dibujada por el launcher. */
final class Hero extends JPanel {
    private final App app;
    private BufferedImage img;
    private String loaded = "";

    Hero(App app) {
        this.app = app;
        setOpaque(false);
        reload();
    }

    void reload() {
        String p = app.st.getString("background", "");
        if (!p.equals(loaded)) {
            loaded = p;
            img = null;
            if (!p.isEmpty()) try { img = ImageIO.read(new File(p)); } catch (Exception ignored) { }
        }
        repaint();
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        int w = getWidth(), h = getHeight();
        g.setClip(new RoundRectangle2D.Float(0, 0, w, h, 64, 64));
        if (img != null) {
            double s = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
            int iw = (int) (img.getWidth() * s), ih = (int) (img.getHeight() * s);
            g.drawImage(img, (w - iw) / 2, (h - ih) / 2, iw, ih, null);
        } else scene(g, w, h);
        g.setPaint(new GradientPaint(0, h * 0.5f, new Color(0, 0, 0, 0), 0, h, new Color(0, 0, 0, 185)));
        g.fillRect(0, 0, w, h);
        g.setFont(Theme.font(Math.max(34, Math.min(66, w / 12)), Font.BOLD));
        String t = "ZXLauncher";
        int ty = h - 62;
        g.setColor(new Color(0, 0, 0, 120));
        g.drawString(t, 38, ty + 3);
        g.setColor(Color.WHITE);
        g.drawString(t, 36, ty);
        g.setFont(Theme.font(14, Font.PLAIN));
        g.setColor(new Color(235, 238, 240));
        g.drawString("Launcher no oficial para Minecraft Java Edition", 38, ty + 28);
        g.dispose();
    }

    private void scene(Graphics2D g, int w, int h) {
        float hue = Theme.hueOf(Theme.accentName);
        g.setPaint(new GradientPaint(0, 0, Color.getHSBColor(hue, 0.55f, 0.20f), 0, h, Color.getHSBColor((hue + 0.08f) % 1f, 0.55f, 0.85f)));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(255, 255, 255, 190));
        for (int i = 0; i < 45; i++) g.fillRect((i * 97) % Math.max(1, w), (i * 53) % Math.max(1, h / 2), 2, 2);
        int b = Math.max(10, w / 56);
        g.setColor(new Color(255, 240, 200));
        g.fillRect(w * 3 / 4, h / 3, b * 3, b * 3);
        Color[] cols = {Color.getHSBColor(hue, 0.35f, 0.38f), Color.getHSBColor(hue, 0.40f, 0.26f), Color.getHSBColor(hue, 0.45f, 0.15f)};
        for (int layer = 0; layer < 3; layer++) {
            g.setColor(cols[layer]);
            double amp = h * (0.20 + 0.06 * layer);
            int baseY = (int) (h * (0.52 + 0.12 * layer));
            for (int x = 0, i = 0; x < w; x += b, i++) {
                double n = Math.sin(i * 0.33 + layer * 2.1) * 0.5 + Math.sin(i * 0.11 + layer) * 0.5;
                int top = baseY - (int) (amp * (n * 0.5 + 0.5));
                top = top / b * b;
                g.fillRect(x, top, b, h - top);
            }
        }
    }
}
