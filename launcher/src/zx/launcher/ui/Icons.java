package zx.launcher.ui;

import java.awt.*;
import java.awt.geom.*;

/** Iconos sencillos dibujados con trazos (sin depender de fuentes ni imágenes). */
final class Icons {
    private Icons() {}

    static void draw(Graphics2D g0, String name, int cx, int cy, int size, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(c);
        float u = size / 24f;
        g.translate(cx - size / 2.0, cy - size / 2.0);
        g.scale(u, u);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (name) {
            case "play": {
                Path2D p = new Path2D.Float();
                p.moveTo(7, 4.5); p.lineTo(19.5, 12); p.lineTo(7, 19.5); p.closePath();
                g.fill(p);
                break;
            }
            case "layers":
                g.draw(new RoundRectangle2D.Float(3.5f, 9.5f, 13, 11, 3, 3));
                g.draw(new RoundRectangle2D.Float(7.5f, 3.5f, 13, 11, 3, 3));
                break;
            case "mods":
                g.draw(new RoundRectangle2D.Float(3.5f, 8.5f, 12, 12, 3, 3));
                g.fill(new Ellipse2D.Float(14f, 3.5f, 6.5f, 6.5f));
                g.draw(new Line2D.Float(15.5f, 13, 20.5f, 13));
                break;
            case "terminal":
                g.draw(new RoundRectangle2D.Float(2.5f, 4.5f, 19, 15, 4, 4));
                g.draw(new Line2D.Float(7, 9.5f, 10.5f, 12));
                g.draw(new Line2D.Float(10.5f, 12, 7, 14.5f));
                g.draw(new Line2D.Float(12.5f, 15, 17, 15));
                break;
            case "settings":
                g.draw(new Ellipse2D.Float(8, 8, 8, 8));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    g.draw(new Line2D.Double(12 + Math.cos(a) * 7, 12 + Math.sin(a) * 7, 12 + Math.cos(a) * 9.5, 12 + Math.sin(a) * 9.5));
                }
                break;
            case "info":
                g.draw(new Ellipse2D.Float(3, 3, 18, 18));
                g.draw(new Line2D.Float(12, 11, 12, 16.5f));
                g.fill(new Ellipse2D.Float(10.8f, 6.8f, 2.4f, 2.4f));
                break;
            case "search":
                g.draw(new Ellipse2D.Float(4, 4, 11, 11));
                g.draw(new Line2D.Float(13.5f, 13.5f, 20, 20));
                break;
            case "download":
                g.draw(new Line2D.Float(12, 4, 12, 15));
                g.draw(new Line2D.Float(7, 10.5f, 12, 15.5f));
                g.draw(new Line2D.Float(17, 10.5f, 12, 15.5f));
                g.draw(new Line2D.Float(5, 20, 19, 20));
                break;
            case "trash":
                g.draw(new RoundRectangle2D.Float(6, 8, 12, 12, 2, 2));
                g.draw(new Line2D.Float(4.5f, 6.5f, 19.5f, 6.5f));
                g.draw(new Line2D.Float(9.5f, 4, 14.5f, 4));
                break;
            case "plus":
                g.draw(new Line2D.Float(12, 5, 12, 19));
                g.draw(new Line2D.Float(5, 12, 19, 12));
                break;
            case "check":
                g.draw(new Line2D.Float(5, 12.5f, 10, 17.5f));
                g.draw(new Line2D.Float(10, 17.5f, 19, 7));
                break;
            default:
                break;
        }
        g.dispose();
    }
}
