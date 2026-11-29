package zx.launcher.ui;

import zx.launcher.core.Updates;
import zx.launcher.core.Version;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.nio.file.Path;

/** Buscar una versión nueva en GitHub y actualizar el launcher con el propio launcher. */
final class UpdateFlow {
    private UpdateFlow() {}

    /** quiet=true: al abrir el launcher (no avisa si no hay nada nuevo ni si falla internet). */
    static void check(final App app, final Component parent, final boolean quiet) {
        new Thread(() -> {
            try {
                final Updates.Info i = Updates.check(app.st);
                SwingUtilities.invokeLater(() -> {
                    if (i == null) {
                        if (!quiet) JOptionPane.showMessageDialog(parent, "Ya tienes la última versión (" + Version.current() + ").", "Actualizaciones", JOptionPane.INFORMATION_MESSAGE);
                    } else offer(app, parent, i);
                });
            } catch (final Exception e) {
                if (!quiet) SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(parent, "No se pudo buscar actualizaciones: " + e.getMessage(), "Actualizaciones", JOptionPane.WARNING_MESSAGE));
            }
        }, "update-check").start();
    }

    private static void offer(final App app, final Component parent, final Updates.Info i) {
        String notes = i.notes == null ? "" : i.notes.trim();
        if (notes.length() > 500) notes = notes.substring(0, 500) + "…";
        String msg = "Hay una versión nueva: " + i.tag + " (tienes " + Version.current() + ").\n"
                + (notes.isEmpty() ? "" : "\n" + notes + "\n") + "\n¿Actualizar ahora?";
        if (!Updates.canSelfUpdate()) {
            Object[] o = {"Abrir la página de descargas", "Más tarde"};
            if (JOptionPane.showOptionDialog(parent, msg.replace("¿Actualizar ahora?", "Esta copia no se puede actualizar sola (está en una carpeta protegida o se ejecuta desde el código fuente). Descárgala desde la página de descargas."),
                    "Actualización disponible", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, o, o[0]) == 0) {
                try { Desktop.getDesktop().browse(new java.net.URI(i.page != null ? i.page : "https://github.com")); } catch (Exception ignored) { }
            }
            return;
        }
        Object[] o = {"Actualizar ahora", "Más tarde"};
        if (JOptionPane.showOptionDialog(parent, msg, "Actualización disponible", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, o, o[0]) != 0) return;
        download(app, parent, i);
    }

    private static void download(final App app, final Component parent, final Updates.Info i) {
        final JDialog d = new JDialog(SwingUtilities.getWindowAncestor(parent), "Actualizando ZXLauncher", Dialog.ModalityType.MODELESS);
        final JLabel l = Theme.label("Descargando " + i.tag + "…", 14, Font.BOLD, Theme.TEXT);
        final M3Progress bar = new M3Progress();
        RoundPanel p = new RoundPanel(new BorderLayout(0, 12), Theme.CARD, 0);
        p.setOpaque(true);
        p.setBackground(Theme.CARD);
        p.setBorder(new EmptyBorder(20, 24, 20, 24));
        p.add(l, BorderLayout.NORTH);
        p.add(bar);
        d.setContentPane(p);
        d.setSize(400, 130);
        d.setLocationRelativeTo(parent);
        d.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        d.setVisible(true);
        new Thread(() -> {
            try {
                Path neu = Updates.download(i, (done, total) -> {
                    final long t = total > 0 ? total : i.size;
                    SwingUtilities.invokeLater(() -> { if (t > 0) bar.setValue((int) (done * 1000 / t)); });
                });
                SwingUtilities.invokeLater(() -> l.setText("Reiniciando…"));
                Updates.applyAndRestart(neu);
                app.log("Actualizando a " + i.tag + ": el launcher se reinicia.");
                Thread.sleep(400);
                System.exit(0);
            } catch (final Exception e) {
                app.log("Actualización: " + e.getMessage());
                SwingUtilities.invokeLater(() -> { d.dispose(); JOptionPane.showMessageDialog(parent, "No se pudo actualizar: " + e.getMessage(), "Actualizaciones", JOptionPane.ERROR_MESSAGE); });
            }
        }, "update-download").start();
    }
}
