package zx.launcher.ui;

import zx.launcher.util.Http;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Icono cuadrado con esquinas redondeadas; se carga en segundo plano y mientras tanto muestra la inicial. */
final class IconView extends JComponent {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(4, r -> { Thread t = new Thread(r, "icons"); t.setDaemon(true); return t; });
    private static final Map<String, BufferedImage> CACHE = new ConcurrentHashMap<String, BufferedImage>();

    private final int size, radius;
    private final String letter;
    private BufferedImage img;

    IconView(int size, int radius, String title, final String url) {
        this.size = size;
        this.radius = radius;
        this.letter = title == null || title.isEmpty() ? "?" : title.substring(0, 1).toUpperCase();
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        if (url != null && !url.isEmpty()) {
            BufferedImage c = CACHE.get(url);
            if (c != null) img = c;
            else POOL.submit(() -> {
                final BufferedImage b = load(url);
                if (b != null) {
                    CACHE.put(url, b);
                    SwingUtilities.invokeLater(() -> { img = b; repaint(); });
                }
            });
        }
    }

    void setImage(BufferedImage b) { img = b; repaint(); }

    /** Descarga la imagen. Modrinth usa WebP, que Java no lee: en ese caso se pide convertida a PNG. */
    private static BufferedImage load(String url) {
        BufferedImage b = read(url);
        if (b == null) {
            try { b = read("https://images.weserv.nl/?w=128&h=128&output=png&url=" + URLEncoder.encode(url, "UTF-8")); } catch (Exception ignored) { }
        }
        return b;
    }

    private static BufferedImage read(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", Http.UA);
            if (c.getResponseCode() >= 400) return null;
            try (InputStream in = c.getInputStream()) { return ImageIO.read(in); }
        } catch (Exception e) {
            return null;
        }
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = G.aa(g0);
        int w = getWidth(), h = getHeight();
        if (img != null) {
            g.setClip(new RoundRectangle2D.Float(0, 0, w, h, radius * 2, radius * 2));
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, 0, 0, w, h, null);
        } else {
            G.fill(g, Theme.ACCENT_CONT, 0, 0, w, h, radius);
            g.setColor(Theme.ON_ACCENT_CONT);
            g.setFont(Theme.font(size * 0.45f, Font.BOLD));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(letter, (w - fm.stringWidth(letter)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
        }
        g.dispose();
    }
}
