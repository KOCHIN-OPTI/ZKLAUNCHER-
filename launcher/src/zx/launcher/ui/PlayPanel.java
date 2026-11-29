package zx.launcher.ui;

import zx.launcher.core.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Pantalla Jugar: tarjeta grande, selector de instalación y botón JUGAR. */
final class PlayPanel extends JPanel {
    private final App app;
    private final MainPanel main;
    private final Hero hero;
    private final FlatCombo<Instance> combo = new FlatCombo<Instance>();
    private final FlatButton playBtn = new FlatButton("JUGAR", FlatButton.Kind.FILLED).icon("play");
    private final M3Progress bar = new M3Progress();
    private final JLabel status = Theme.label(" ", 12, Font.PLAIN, Theme.SUB);
    private boolean updating;

    PlayPanel(final App app, final MainPanel main) {
        super(new BorderLayout(0, 14));
        this.app = app;
        this.main = main;
        setOpaque(false);
        setBorder(new EmptyBorder(8, 8, 4, 8));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(4, 6, 0, 0));
        head.add(Theme.label("Minecraft: Java Edition", 24, Font.BOLD, Theme.TEXT));
        add(head, BorderLayout.NORTH);

        hero = new Hero(app);
        add(hero, BorderLayout.CENTER);

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foc) {
                JLabel c = (JLabel) super.getListCellRendererComponent(l, v, i, sel, foc);
                c.setOpaque(true);
                c.setBackground(sel && i >= 0 ? Theme.ACCENT_CONT : Theme.CARD_HI);
                c.setForeground(sel && i >= 0 ? Theme.ON_ACCENT_CONT : Theme.TEXT);
                c.setBorder(new EmptyBorder(6, 14, 6, 12));
                if (v instanceof Instance) {
                    Instance in = (Instance) v;
                    c.setText("<html><b>" + esc(in.name) + "</b><br><small>" + esc(in.subtitle()) + "</small></html>");
                }
                return c;
            }
        });
        combo.setPreferredSize(new Dimension(300, 68));
        combo.addActionListener(e -> {
            if (updating) return;
            Instance i = (Instance) combo.getSelectedItem();
            if (i != null) app.select(i);
        });
        playBtn.setFont(Theme.font(22, Font.BOLD));
        playBtn.setPreferredSize(new Dimension(230, 68));
        playBtn.addActionListener(e -> toggle());

        JPanel row = new JPanel(new BorderLayout(16, 0));
        row.setOpaque(false);
        row.add(combo);
        row.add(playBtn, BorderLayout.EAST);

        JPanel under = new JPanel(new BorderLayout(0, 6));
        under.setOpaque(false);
        under.add(bar, BorderLayout.NORTH);
        under.add(status, BorderLayout.SOUTH);

        JPanel bottom = new JPanel(new BorderLayout(0, 10));
        bottom.setOpaque(false);
        bottom.add(row, BorderLayout.NORTH);
        bottom.add(under, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        app.onInstances(this::reloadInstances);
        app.onSettings(hero::reload);
        reloadInstances();
    }

    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    private void reloadInstances() {
        updating = true;
        combo.removeAllItems();
        Instance sel = app.selected();
        for (Instance i : app.im.list()) { combo.addItem(i); if (sel != null && i.id.equals(sel.id)) combo.setSelectedItem(i); }
        updating = false;
        hero.setInstance(sel);
    }

    private void progress(final String msg, final double f) {
        SwingUtilities.invokeLater(() -> { status.setText(msg); bar.setValue((int) (f * 1000)); });
    }

    private volatile Thread worker;
    private volatile Process proc;

    private void setButton(final String text, final String icon, final boolean danger) {
        SwingUtilities.invokeLater(() -> { playBtn.setText(text); playBtn.icon(icon); playBtn.setDanger(danger); playBtn.setEnabled(true); });
    }

    /** Jugar si está parado; si está preparando o ya corriendo, lo detiene. */
    private void toggle() {
        if (worker == null) start(); else stop();
    }

    private void stop() {
        app.log("== Deteniendo ==");
        final Process p = proc;
        if (p != null) {
            p.destroy();
            new Thread(() -> {
                try { Thread.sleep(4000); } catch (InterruptedException ignored) { }
                if (p.isAlive()) p.destroyForcibly();
            }, "kill").start();
        } else {
            Thread w = worker;
            if (w != null) w.interrupt();
        }
    }

    private void start() {
        final Instance inst = (Instance) combo.getSelectedItem();
        final Account acc = app.am.selected();
        if (inst == null) { JOptionPane.showMessageDialog(this, "Crea una instalación primero."); return; }
        if (acc == null) {
            JOptionPane.showMessageDialog(this, "Agrega una cuenta (arriba a la izquierda) para jugar.");
            return;
        }
        combo.setEnabled(false);
        setButton("CANCELAR", "", true);
        worker = new Thread(() -> {
            try {
                Process p = Launcher.run(inst, acc, app.st, app.im, this::progress, app::log);
                proc = p;
                app.log("== Minecraft iniciado ==");
                progress("Minecraft está abierto", 1);
                setButton("DETENER", "", true);
                try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) app.log(line);
                }
                app.log("== El juego se cerró (código " + p.waitFor() + ") ==");
            } catch (InterruptedException ex) {
                app.log("== Cancelado ==");
            } catch (Exception ex) {
                final String m = String.valueOf(ex.getMessage());
                app.log("ERROR: " + m);
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(PlayPanel.this, m, "No se pudo iniciar", JOptionPane.ERROR_MESSAGE));
            } finally {
                proc = null;
                worker = null;
                Thread.interrupted();
                progress(" ", 0);
                setButton("JUGAR", "play", false);
                SwingUtilities.invokeLater(() -> combo.setEnabled(true));
            }
        }, "launch");
        worker.start();
    }
}
