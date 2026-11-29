package zx.launcher.ui;

import zx.launcher.core.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Mods: explorar Modrinth / CurseForge con iconos, filtrar por cargador y versión, e instalar con dependencias. */
final class ModsPanel extends JPanel {
    private final App app;
    private final JTextField query = Theme.field("", 20);
    private final Chip srcMr = new Chip(Mods.MODRINTH), srcCf = new Chip(Mods.CURSEFORGE);
    private final Chip lFabric = new Chip("Fabric"), lForge = new Chip("Forge"), lNeo = new Chip("NeoForge"), lQuilt = new Chip("Quilt");
    private final Chip sRel = new Chip("Relevancia"), sDown = new Chip("Descargas"), sRec = new Chip("Recientes");
    private final FlatCombo<String> mcCombo = new FlatCombo<String>();
    private final JLabel target = Theme.label(" ", 13, Font.BOLD, Theme.SUB);
    private final Chip tabExplore = new Chip("Explorar"), tabInstalled = new Chip("Instalados");
    private final TrackingPanel results = new TrackingPanel(), installedBox = new TrackingPanel();
    private final CardLayout tabs = new CardLayout();
    private final JPanel tabHost = new JPanel(tabs);
    private final JLabel status = Theme.label(" ", 12, Font.PLAIN, Theme.SUB);
    private final FlatButton more = new FlatButton("Cargar más", FlatButton.Kind.TONAL);
    private final List<Mods.Hit> shown = new ArrayList<Mods.Hit>();
    private boolean filling;
    private int searchSeq;

    ModsPanel(final App app) {
        super(new BorderLayout(0, 12));
        this.app = app;
        setOpaque(false);
        setBorder(new EmptyBorder(8, 8, 4, 8));
        add(Theme.label("Mods", 24, Font.BOLD, Theme.TEXT), BorderLayout.NORTH);

        // ---- filtros
        RoundPanel filters = new RoundPanel(new GridBagLayout(), Theme.CARD, 28);
        filters.setBorder(new EmptyBorder(14, 16, 14, 16));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 8);
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 0; c.gridx = 0; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        filters.add(query, c);
        FlatButton go = new FlatButton("Buscar", true).icon("search");
        c.gridx = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        filters.add(go, c);
        c.gridy = 1; c.gridx = 0; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL;
        filters.add(chipRow("Fuente", srcMr, srcCf), c);
        c.gridy = 2;
        filters.add(chipRow("Cargador", lFabric, lForge, lNeo, lQuilt), c);
        c.gridy = 3;
        JPanel sortRow = chipRow("Ordenar", sRel, sDown, sRec);
        sortRow.add(Box.createHorizontalStrut(14));
        sortRow.add(Theme.label("Versión", 12, Font.BOLD, Theme.SUB));
        mcCombo.setPreferredSize(new Dimension(150, 40));
        sortRow.add(mcCombo);
        filters.add(sortRow, c);
        c.gridy = 4;
        filters.add(target, c);

        ButtonGroup g1 = new ButtonGroup(), g2 = new ButtonGroup(), g3 = new ButtonGroup(), g4 = new ButtonGroup();
        for (Chip x : new Chip[]{srcMr, srcCf}) g1.add(x);
        for (Chip x : new Chip[]{lFabric, lForge, lNeo, lQuilt}) g2.add(x);
        for (Chip x : new Chip[]{sRel, sDown, sRec}) g3.add(x);
        g4.add(tabExplore); g4.add(tabInstalled);
        srcMr.setSelected(true); sRel.setSelected(true); tabExplore.setSelected(true);

        // ---- pestañas
        JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tabRow.setOpaque(false);
        tabRow.add(tabExplore); tabRow.add(tabInstalled);
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(filters);
        top.add(tabRow, BorderLayout.SOUTH);

        results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
        installedBox.setLayout(new BoxLayout(installedBox, BoxLayout.Y_AXIS));
        JPanel explore = new JPanel(new BorderLayout(0, 8));
        explore.setOpaque(false);
        explore.add(scroll(results));
        JPanel eb = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        eb.setOpaque(false);
        eb.add(more); eb.add(status);
        explore.add(eb, BorderLayout.SOUTH);
        tabHost.setOpaque(false);
        tabHost.add(explore, "explore");
        tabHost.add(scroll(installedBox), "installed");

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(top, BorderLayout.NORTH);
        center.add(tabHost);
        add(center);

        go.addActionListener(e -> search(true));
        query.addActionListener(e -> search(true));
        more.addActionListener(e -> search(false));
        more.setVisible(false);
        for (Chip x : new Chip[]{srcMr, srcCf, lFabric, lForge, lNeo, lQuilt, sRel, sDown, sRec}) x.addActionListener(e -> search(true));
        mcCombo.addActionListener(e -> { if (!filling) search(true); });
        tabExplore.addActionListener(e -> tabs.show(tabHost, "explore"));
        tabInstalled.addActionListener(e -> { tabs.show(tabHost, "installed"); refreshInstalled(); });
        app.onInstances(this::refresh);
        refresh();
        loadVersions();
    }

    private static JScrollPane scroll(JComponent c) {
        return Scrolls.style(new JScrollPane(c));
    }

    private JPanel chipRow(String label, Chip... chips) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        p.setOpaque(false);
        JLabel l = Theme.label(label, 12, Font.BOLD, Theme.SUB);
        l.setPreferredSize(new Dimension(70, 20));
        p.add(l);
        for (Chip x : chips) p.add(x);
        return p;
    }

    // ------------------------------------------------------------------ estado
    private String selLoader() {
        return lForge.isSelected() ? Instance.FORGE : lNeo.isSelected() ? Instance.NEOFORGE : lQuilt.isSelected() ? Instance.QUILT : Instance.FABRIC;
    }

    private String selMc() { return (String) mcCombo.getSelectedItem(); }

    /** Versión de Minecraft de la instalación (si es una versión con OptiFine, la base: 1.8.9-OptiFine… → 1.8.9). */
    private String instMc(Instance i) {
        String m = "latest".equals(i.mcVersion) ? VersionManager.latestRelease() : i.mcVersion;
        int k = m == null ? -1 : m.indexOf("-OptiFine");
        return k > 0 ? m.substring(0, k) : m;
    }

    private void loadVersions() {
        new Thread(() -> {
            final List<VersionManager.Entry> l = VersionManager.list(false);
            SwingUtilities.invokeLater(() -> {
                filling = true;
                mcCombo.removeAllItems();
                for (VersionManager.Entry e : l) if (!"local".equals(e.type)) mcCombo.addItem(e.id);
                Instance i = app.selected();
                String want = i == null ? null : instMc(i);
                if (want != null) mcCombo.setSelectedItem(want);
                filling = false;
                search(true);
            });
        }, "mods-versions").start();
    }

    /** Al cambiar la instalación activa, los filtros se alinean con ella. */
    void refresh() {
        Instance i = app.selected();
        if (i == null) { target.setText("Sin instalación"); return; }
        target.setText("Instalando en:  " + i.name + "   (" + i.subtitle() + ")");
        if (!Instance.VANILLA.equals(i.loader)) {
            (Instance.FORGE.equals(i.loader) ? lForge : Instance.NEOFORGE.equals(i.loader) ? lNeo : Instance.QUILT.equals(i.loader) ? lQuilt : lFabric).setSelected(true);
        }
        String m = instMc(i);
        if (m != null && mcCombo.getItemCount() > 0 && !m.equals(selMc())) {
            filling = true;
            mcCombo.setSelectedItem(m);
            filling = false;
        }
        refreshInstalled();
    }

    // ------------------------------------------------------------------ búsqueda
    private void search(final boolean reset) {
        final String mc = selMc();
        if (mc == null) return;
        final int seq = reset ? ++searchSeq : searchSeq;
        final int offset = reset ? 0 : shown.size();
        final String src = srcMr.isSelected() ? Mods.MODRINTH : Mods.CURSEFORGE, q = query.getText().trim(), ld = selLoader();
        final String sort = sDown.isSelected() ? "downloads" : sRec.isSelected() ? "recent" : "relevance";
        status.setText("Buscando…");
        more.setEnabled(false);
        if (reset) { shown.clear(); results.removeAll(); results.revalidate(); results.repaint(); }
        new Thread(() -> {
            try {
                final List<Mods.Hit> r = Mods.search(src, q, ld, mc, sort, offset, app.st);
                SwingUtilities.invokeLater(() -> {
                    if (seq != searchSeq) return;
                    Set<String> have = installedIds();
                    for (Mods.Hit h : r) { shown.add(h); results.add(card(h, have.contains(h.source + ":" + h.id))); results.add(Box.createVerticalStrut(10)); }
                    results.revalidate();
                    results.repaint();
                    more.setVisible(r.size() >= Mods.PAGE);
                    more.setEnabled(true);
                    status.setText(shown.isEmpty() ? "Sin resultados para esta versión y cargador." : shown.size() + " mods");
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> { if (seq == searchSeq) { status.setText(String.valueOf(ex.getMessage())); more.setEnabled(true); } });
            }
        }, "mods-search").start();
    }

    private Set<String> installedIds() {
        Set<String> s = new HashSet<String>();
        Instance i = app.selected();
        if (i != null) for (Mods.Installed m : Mods.installed(i)) s.add(m.source + ":" + m.id);
        return s;
    }

    // ------------------------------------------------------------------ tarjetas
    private JComponent card(final Mods.Hit h, boolean installed) {
        RoundPanel p = new RoundPanel(new BorderLayout(14, 0), Theme.CARD, 24);
        p.setBorder(new EmptyBorder(12, 12, 12, 16));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        p.setPreferredSize(new Dimension(100, 96));
        p.add(new IconView(68, 18, h.title, h.icon), BorderLayout.WEST);

        JLabel title = Theme.label(h.title, 15, Font.BOLD, Theme.TEXT);
        JLabel meta = Theme.label("de " + h.author + "  ·  " + fmt(h.downloads) + " descargas  ·  " + h.source, 12, Font.PLAIN, Theme.SUB);
        JLabel desc = Theme.label(h.desc, 12, Font.PLAIN, Theme.TEXT);
        for (JLabel l : new JLabel[]{title, meta, desc}) l.setMinimumSize(new Dimension(0, 18));
        JPanel text = new JPanel(new GridLayout(3, 1, 0, 2));
        text.setOpaque(false);
        text.add(title); text.add(meta); text.add(desc);
        text.setMinimumSize(new Dimension(0, 60));
        p.add(text);

        final FlatButton b = installed ? new FlatButton("Instalado", FlatButton.Kind.TONAL) : new FlatButton("Instalar", true).icon("download");
        b.setEnabled(!installed);
        b.addActionListener(e -> install(h, b));
        JPanel east = new JPanel(new GridBagLayout());
        east.setOpaque(false);
        east.add(b);
        p.add(east, BorderLayout.EAST);
        return p;
    }

    private static String fmt(long n) { return n >= 1000000 ? String.format("%.1fM", n / 1e6) : n >= 1000 ? (n / 1000) + "k" : String.valueOf(n); }

    // ------------------------------------------------------------------ instalar
    private void install(final Mods.Hit h, final FlatButton btn) {
        Instance sel = app.selected();
        final String mc = selMc(), ld = selLoader();
        if (sel == null || mc == null) return;
        Instance t = sel;
        boolean same = ld.equals(sel.loader) && mc.equals(instMc(sel));
        if (!same) {
            String lbl = label(ld);
            int r = JOptionPane.showConfirmDialog(this, "La instalación «" + sel.name + "» es " + sel.subtitle() + ".\n¿Crear una instalación nueva «" + lbl + " " + mc + "» e instalar el mod ahí?",
                    "Otro cargador o versión", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (r != JOptionPane.YES_OPTION) return;
            t = app.im.create(lbl + " " + mc);
            t.loader = ld;
            t.mcVersion = mc;
            app.im.save(t);
            app.select(t);
        }
        final Instance target = t;
        btn.setEnabled(false);
        status.setText("Instalando " + h.title + " y sus dependencias…");
        new Thread(() -> {
            try {
                final List<String> names = Mods.install(h, target, mc, app.st, app::log);
                SwingUtilities.invokeLater(() -> {
                    String deps = names.size() > 1 ? "  +  dependencias: " + String.join(", ", names.subList(1, names.size())) : "";
                    status.setText("Instalado: " + h.title + deps);
                    btn.setText("Instalado");
                    refreshInstalled();
                });
            } catch (final Exception ex) {
                app.log("Mods: " + ex.getMessage());
                SwingUtilities.invokeLater(() -> {
                    btn.setEnabled(true);
                    status.setText(" ");
                    JOptionPane.showMessageDialog(ModsPanel.this, String.valueOf(ex.getMessage()), "Mods", JOptionPane.WARNING_MESSAGE);
                });
            }
        }, "mods-install").start();
    }

    private static String label(String loader) {
        return Instance.FORGE.equals(loader) ? "Forge" : Instance.NEOFORGE.equals(loader) ? "NeoForge" : Instance.QUILT.equals(loader) ? "Quilt" : "Fabric";
    }

    // ------------------------------------------------------------------ instalados
    private void refreshInstalled() {
        installedBox.removeAll();
        final Instance i = app.selected();
        if (i != null) {
            List<Mods.Installed> l = Mods.installed(i);
            tabInstalled.setText("Instalados (" + l.size() + ")");
            for (final Mods.Installed m : l) {
                RoundPanel p = new RoundPanel(new BorderLayout(14, 0), Theme.CARD, 22);
                p.setBorder(new EmptyBorder(10, 12, 10, 14));
                p.setAlignmentX(Component.LEFT_ALIGNMENT);
                p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
                p.setPreferredSize(new Dimension(100, 70));
                p.add(new IconView(48, 14, m.title, null), BorderLayout.WEST);
                JPanel text = new JPanel(new GridLayout(2, 1));
                text.setOpaque(false);
                JLabel t1 = Theme.label(m.title, 14, Font.BOLD, Theme.TEXT), t2 = Theme.label(m.file + (m.source.equals("manual") ? "  ·  agregado a mano" : "  ·  " + m.source), 12, Font.PLAIN, Theme.SUB);
                t1.setMinimumSize(new Dimension(0, 18)); t2.setMinimumSize(new Dimension(0, 18));
                text.add(t1); text.add(t2);
                text.setMinimumSize(new Dimension(0, 40));
                p.add(text);
                FlatButton rm = new FlatButton("Quitar", FlatButton.Kind.OUTLINED).icon("trash");
                rm.addActionListener(e -> {
                    try { Mods.remove(i, m); refreshInstalled(); } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage()); }
                });
                JPanel east = new JPanel(new GridBagLayout());
                east.setOpaque(false);
                east.add(rm);
                p.add(east, BorderLayout.EAST);
                installedBox.add(p);
                installedBox.add(Box.createVerticalStrut(8));
            }
            if (l.isEmpty()) installedBox.add(Theme.label("Todavía no hay mods en esta instalación.", 13, Font.PLAIN, Theme.SUB));
        }
        installedBox.revalidate();
        installedBox.repaint();
    }
}
