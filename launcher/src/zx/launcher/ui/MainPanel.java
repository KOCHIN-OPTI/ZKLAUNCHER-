package zx.launcher.ui;

import zx.launcher.core.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Barra lateral (estilo Material 3) + contenido. Separado de la ventana para poder reutilizarlo y probarlo. */
public final class MainPanel extends JPanel {
    private final App app;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ModsPanel mods;

    public MainPanel(final App app) {
        super(new BorderLayout(14, 0));
        this.app = app;
        setBackground(Theme.BG);
        setBorder(new EmptyBorder(14, 14, 14, 14));
        content.setOpaque(false);
        mods = new ModsPanel(app);
        content.add(new PlayPanel(app, this), "play");
        content.add(new InstancesPanel(app), "inst");
        content.add(mods, "mods");
        content.add(new ConsolePanel(app), "console");
        content.add(new SettingsPanel(app), "settings");
        content.add(new AboutPanel(app), "about");

        RoundPanel side = new RoundPanel(null, Theme.SIDE, 32);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(new EmptyBorder(18, 14, 16, 14));
        side.setPreferredSize(new Dimension(256, 0));

        JLabel logo = Theme.label("ZXLauncher", 22, Font.BOLD, Theme.TEXT);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        logo.setBorder(new EmptyBorder(0, 10, 0, 0));
        side.add(logo);
        side.add(Box.createVerticalStrut(16));

        final AccountCard card = new AccountCard(app, true, this);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        side.add(card);
        side.add(Box.createVerticalStrut(18));
        app.onAccounts(card::refresh);

        ButtonGroup g = new ButtonGroup();
        side.add(nav(g, "play", "Jugar", "play", true));
        side.add(Box.createVerticalStrut(6));
        side.add(nav(g, "layers", "Instalaciones", "inst", false));
        side.add(Box.createVerticalStrut(6));
        side.add(nav(g, "mods", "Mods", "mods", false));
        side.add(Box.createVerticalStrut(6));
        side.add(nav(g, "terminal", "Consola", "console", false));
        side.add(Box.createVerticalGlue());
        side.add(nav(g, "settings", "Ajustes", "settings", false));
        side.add(Box.createVerticalStrut(6));
        side.add(nav(g, "info", "Acerca de", "about", false));
        side.add(Box.createVerticalStrut(10));
        JLabel v = Theme.label("v" + GameLauncher.VERSION, 11, Font.PLAIN, Theme.SUB);
        v.setAlignmentX(Component.LEFT_ALIGNMENT);
        v.setBorder(new EmptyBorder(0, 12, 0, 0));
        side.add(v);

        add(side, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
    }

    private NavButton nav(ButtonGroup g, String icon, String label, final String card, boolean sel) {
        NavButton b = new NavButton(icon, label);
        b.setSelected(sel);
        b.addActionListener(e -> { cards.show(content, card); if ("mods".equals(card)) mods.refresh(); });
        g.add(b);
        return b;
    }

    // ------------------------------------------------------------------ menú de cuentas
    void showAccountMenu(Component anchor) {
        final JPopupMenu pop = new JPopupMenu() {
            @Override protected void paintComponent(Graphics g) { }
            @Override protected void paintBorder(Graphics g) { }
        };
        pop.setOpaque(false);
        pop.setBorder(BorderFactory.createEmptyBorder());
        RoundPanel box = new RoundPanel(null, Theme.CARD_HI, 26);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(new EmptyBorder(10, 10, 10, 10));
        final Account cur = app.am.selected();
        for (final Account a : app.am.all()) {
            final MenuRow row = new MenuRow(null, a.username, a.isEly() ? "Cuenta Ely.by" : "Cuenta offline", false,
                    () -> { pop.setVisible(false); app.am.select(a); app.fireAccounts(); });
            row.checked(cur != null && cur.id.equals(a.id)).head(zx.launcher.core.Skins.cached(a));
            new Thread(() -> {
                final java.awt.image.BufferedImage h = zx.launcher.core.Skins.head(a);
                SwingUtilities.invokeLater(() -> row.head(h));
            }, "skin-row").start();
            box.add(row);
            box.add(Box.createVerticalStrut(2));
        }
        if (!app.am.all().isEmpty()) box.add(Box.createVerticalStrut(6));
        boolean browser = !Config.elyClientId(app.st).isEmpty();
        box.add(new MenuRow("download", browser ? "Iniciar sesión con Ely.by (navegador)" : "Iniciar sesión con Ely.by", null, false,
                () -> { pop.setVisible(false); if (browser) loginEly(); else loginElyPassword(); }));
        if (browser) box.add(new MenuRow("download", "Ely.by con usuario y contraseña", null, false, () -> { pop.setVisible(false); loginElyPassword(); }));
        box.add(new MenuRow("plus", "Agregar cuenta offline", null, false, () -> { pop.setVisible(false); addOffline(); }));
        if (cur != null) {
            box.add(Box.createVerticalStrut(6));
            box.add(new MenuRow("trash", "Eliminar «" + cur.username + "»", null, true, () -> {
                pop.setVisible(false);
                if (JOptionPane.showConfirmDialog(MainPanel.this, "¿Eliminar la cuenta " + cur.username + "?", "Eliminar cuenta", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    app.am.remove(cur);
                    app.fireAccounts();
                }
            }));
        }
        pop.add(box);
        pop.show(anchor, 0, anchor.getHeight() + 6);
    }

    private void addOffline() {
        String n = JOptionPane.showInputDialog(this, "Nombre de usuario (3-16 caracteres: letras, números o _):", "Cuenta offline", JOptionPane.PLAIN_MESSAGE);
        if (n == null) return;
        try { app.am.addOffline(n.trim()); app.fireAccounts(); }
        catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
    }

    private void loginElyPassword() {
        final JTextField user = new JTextField(20);
        final JPasswordField pass = new JPasswordField(20);
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 6));
        p.add(new JLabel("Usuario o correo de Ely.by:"));
        p.add(user);
        p.add(new JLabel("Contraseña:"));
        p.add(pass);
        p.add(new JLabel("<html><small>Con verificación en dos pasos escribe: contraseña:código</small></html>"));
        if (JOptionPane.showConfirmDialog(this, p, "Ely.by", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        final String u = user.getText().trim(), pw = new String(pass.getPassword());
        if (u.isEmpty() || pw.isEmpty()) return;
        app.log("Iniciando sesión en Ely.by…");
        new Thread(() -> {
            try {
                final Account a = ElyAuth.loginPassword(u, pw);
                app.am.addEly(a);
                app.log("Sesión de Ely.by iniciada: " + a.username);
                app.fireAccounts();
            } catch (final Exception ex) {
                app.log("Ely.by: " + ex.getMessage());
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(MainPanel.this, String.valueOf(ex.getMessage()), "Ely.by", JOptionPane.ERROR_MESSAGE));
            }
        }, "ely-login").start();
    }

    private void loginEly() {
        app.log("Abriendo el navegador para iniciar sesión en Ely.by…");
        JOptionPane.showMessageDialog(this, "Se abrirá tu navegador. Inicia sesión en Ely.by y vuelve aquí.", "Ely.by", JOptionPane.INFORMATION_MESSAGE);
        final String id = Config.elyClientId(app.st), sec = Config.elySecret(app.st);
        new Thread(() -> {
            try {
                final Account a = ElyAuth.login(id, sec);
                app.am.addEly(a);
                app.log("Sesión de Ely.by iniciada: " + a.username);
                app.fireAccounts();
            } catch (final Exception ex) {
                app.log("Ely.by: " + ex.getMessage());
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(MainPanel.this, String.valueOf(ex.getMessage()), "Ely.by", JOptionPane.ERROR_MESSAGE));
            }
        }, "ely-login").start();
    }
}
