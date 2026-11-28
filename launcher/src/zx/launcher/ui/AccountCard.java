package zx.launcher.ui;

import zx.launcher.core.Account;
import zx.launcher.core.Skins;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/** Tarjeta de la cuenta activa con la cara de su skin (Ely.by u offline) como foto de perfil. */
final class AccountCard extends RoundPanel {
    private final App app;
    private final JLabel name = Theme.label(" ", 15, Font.BOLD, Theme.TEXT);
    private final JLabel sub = Theme.label(" ", 12, Font.PLAIN, Theme.SUB);
    private final Avatar avatar = new Avatar();
    private String shownFor = "";

    private final class Avatar extends JComponent {
        BufferedImage head;
        String letter = "?";
        Color color = Theme.ACCENT_CONT;
        Avatar() { setPreferredSize(new Dimension(48, 48)); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = G.aa(g0);
            int w = getWidth(), h = getHeight();
            if (head != null) {
                g.setClip(new RoundRectangle2D.Float(0, 0, w, h, 28, 28));
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(head, 0, 0, w, h, null);
            } else {
                G.fill(g, color, 0, 0, w, h, 14);
                g.setColor(Theme.ON_ACCENT_CONT);
                g.setFont(Theme.font(22, Font.BOLD));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(letter, (w - fm.stringWidth(letter)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2);
            }
            g.dispose();
        }
    }

    AccountCard(final App app, boolean arrow, final MainPanel main) {
        super(new BorderLayout(12, 0), Theme.CARD_HI, 26);
        this.app = app;
        setBorder(new EmptyBorder(10, 12, 10, 14));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(name);
        text.add(sub);
        add(avatar, BorderLayout.WEST);
        add(text, BorderLayout.CENTER);
        if (arrow) add(new JComponent() {
            { setPreferredSize(new Dimension(18, 18)); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = G.aa(g0);
                g.setColor(Theme.SUB);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(3, 7, 9, 13);
                g.drawLine(9, 13, 15, 7);
                g.dispose();
            }
        }, BorderLayout.EAST);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { main.showAccountMenu(AccountCard.this); }
        });
        refresh();
    }

    void refresh() {
        final Account a = app.am.selected();
        if (a == null) {
            name.setText("Sin cuenta");
            sub.setText("Toca para agregar una");
            avatar.head = null;
            avatar.letter = "+";
            shownFor = "";
        } else {
            name.setText(a.username);
            sub.setText(a.isEly() ? "Cuenta Ely.by" : "Cuenta offline");
            avatar.letter = a.username.substring(0, 1).toUpperCase();
            final String key = a.type + ":" + a.username;
            if (!key.equals(shownFor)) {
                shownFor = key;
                avatar.head = null;
                new Thread(() -> {
                    final BufferedImage h = Skins.head(a);
                    SwingUtilities.invokeLater(() -> { if (key.equals(shownFor)) { avatar.head = h; avatar.repaint(); } });
                }, "skin").start();
            }
        }
        repaint();
    }
}
