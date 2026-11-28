package zx.launcher.ui;

import zx.launcher.core.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

/** Instalaciones: crear, configurar (versión, cargador, RAM, Java, rendimiento), OptiFine y eliminar. */
final class InstancesPanel extends JPanel {
    private static final class Item {
        final String id, label;
        Item(String id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    private final App app;
    private final DefaultListModel<Instance> model = new DefaultListModel<Instance>();
    private final JList<Instance> list = new JList<Instance>(model);
    private Instance cur;

    private final JTextField name = Theme.field("", 24);
    private final FlatCombo<Item> version = new FlatCombo<Item>();
    private final JCheckBox snaps = new JCheckBox("Mostrar snapshots y versiones antiguas");
    private final FlatCombo<String> loader = new FlatCombo<String>(new String[]{"Vanilla (sin mods)", "Fabric", "Quilt", "Forge", "NeoForge"});
    private final JCheckBox ramAuto = new JCheckBox();
    private final JSpinner ram = new JSpinner(new SpinnerNumberModel(2048, 512, 32768, 256));
    private final JTextField java = Theme.field("", 24);
    private final FlatCombo<String> profile = new FlatCombo<String>(new String[]{"Equilibrado (recomendado)", "Ahorro (PC lenta)", "Ninguno"});
    private final JCheckBox perf = new JCheckBox("Instalar mods de rendimiento (Sodium, Lithium…)");
    private final JTextField jvm = Theme.field("", 24);
    private final JLabel status = Theme.label(" ", 12, Font.PLAIN, Theme.SUB);

    InstancesPanel(final App app) {
        super(new BorderLayout(16, 12));
        this.app = app;
        setOpaque(false);
        setBorder(new EmptyBorder(8, 8, 4, 8));
        add(Theme.label("Instalaciones", 24, Font.BOLD, Theme.TEXT), BorderLayout.NORTH);

        // ---- lista
        list.setOpaque(false);
        list.setFixedCellHeight(62);
        final ListCell cell = new ListCell();
        list.setCellRenderer((l, v, i, sel, foc) -> cell.set(v.name, v.subtitle(), sel));
        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting() && list.getSelectedValue() != null) fill(list.getSelectedValue()); });
        JScrollPane lsp = new JScrollPane(list);
        lsp.setBorder(null);
        lsp.setViewportBorder(null);
        lsp.setOpaque(false);
        lsp.getViewport().setOpaque(false);
        FlatButton nw = new FlatButton("Nueva instalación", true).icon("plus");
        nw.addActionListener(e -> create());
        RoundPanel left = new RoundPanel(new BorderLayout(0, 10), Theme.CARD, 28);
        left.setBorder(new EmptyBorder(12, 10, 12, 10));
        left.setPreferredSize(new Dimension(250, 0));
        left.add(lsp);
        left.add(nw, BorderLayout.SOUTH);
        add(left, BorderLayout.WEST);

        // ---- formulario
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 10);
        c.anchor = GridBagConstraints.WEST;
        int r = 0;
        r = row(form, c, r, "Nombre", name);
        r = row(form, c, r, "Versión de Minecraft", version);
        r = row(form, c, r, "", snaps);
        r = row(form, c, r, "Cargador de mods", loader);
        r = row(form, c, r, "Memoria RAM", ramBox());
        JPanel jp = new JPanel(new BorderLayout(8, 0));
        jp.setOpaque(false);
        jp.add(java);
        FlatButton br = new FlatButton("Examinar…", FlatButton.Kind.TONAL);
        br.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) java.setText(fc.getSelectedFile().getAbsolutePath());
        });
        jp.add(br, BorderLayout.EAST);
        r = row(form, c, r, "Java (vacío = automático)", jp);
        r = row(form, c, r, "Rendimiento", profile);
        r = row(form, c, r, "", perf);
        r = row(form, c, r, "Argumentos extra de JVM", jvm);

        for (JCheckBox cb : new JCheckBox[]{snaps, ramAuto, perf}) { cb.setOpaque(false); cb.setForeground(Theme.TEXT); }
        snaps.addActionListener(e -> loadVersions());
        ramAuto.addActionListener(e -> ram.setEnabled(!ramAuto.isSelected()));
        loader.addActionListener(e -> perf.setEnabled(loader.getSelectedIndex() != 0));

        FlatButton save = new FlatButton("Guardar", true), del = new FlatButton("Eliminar", FlatButton.Kind.OUTLINED).icon("trash");
        FlatButton open = new FlatButton("Carpeta", FlatButton.Kind.TONAL), opti = new FlatButton("OptiFine", FlatButton.Kind.TONAL);
        save.addActionListener(e -> save());
        del.addActionListener(e -> delete());
        opti.addActionListener(e -> optifine());
        open.addActionListener(e -> {
            if (cur == null) return;
            try { cur.dir().toFile().mkdirs(); Desktop.getDesktop().open(cur.dir().toFile()); }
            catch (Exception ex) { JOptionPane.showMessageDialog(this, cur.dir().toString()); }
        });
        JPanel btns = new JPanel(new GridLayout(1, 4, 8, 0));
        btns.setOpaque(false);
        btns.add(save); btns.add(opti); btns.add(open); btns.add(del);
        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.setOpaque(false);
        south.add(btns, BorderLayout.NORTH);
        south.add(status, BorderLayout.SOUTH);

        TrackingPanel formWrap = new TrackingPanel();
        formWrap.add(form, BorderLayout.NORTH);
        JScrollPane fsp = new JScrollPane(formWrap);
        fsp.setBorder(null);
        fsp.setViewportBorder(null);
        fsp.setOpaque(false);
        fsp.getViewport().setOpaque(false);
        RoundPanel right = new RoundPanel(new BorderLayout(0, 10), Theme.CARD, 28);
        right.setBorder(new EmptyBorder(16, 18, 14, 18));
        right.add(fsp);
        right.add(south, BorderLayout.SOUTH);
        add(right, BorderLayout.CENTER);

        app.onInstances(this::reload);
        reload();
        loadVersions();
    }

    private JComponent ramBox() {
        long t = Optimizer.totalRamMb();
        ramAuto.setText("Automática (" + Optimizer.autoRamMb() + " MB)");
        ramAuto.setToolTipText("Tu equipo tiene " + t + " MB de RAM");
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        p.setOpaque(false);
        p.add(ramAuto);
        p.add(Box.createHorizontalStrut(12));
        ram.setMaximumSize(new Dimension(110, 36));
        p.add(ram);
        p.add(Box.createHorizontalStrut(6));
        p.add(Theme.label("MB", 12, Font.PLAIN, Theme.SUB));
        p.add(Box.createHorizontalGlue());
        return p;
    }

    private int row(JPanel p, GridBagConstraints c, int r, String label, JComponent comp) {
        c.gridx = 0; c.gridy = r; c.fill = GridBagConstraints.NONE;
        p.add(Theme.label(label, 12, Font.BOLD, Theme.SUB), c);
        c.gridx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1;
        p.add(comp, c);
        c.weightx = 0;
        return r + 1;
    }

    private void reload() {
        Instance keep = cur;
        model.clear();
        List<Instance> l = app.im.list();
        for (Instance i : l) model.addElement(i);
        Instance sel = null;
        for (Instance i : l) if (keep != null && i.id.equals(keep.id)) sel = i;
        if (sel == null) sel = app.selected();
        if (sel != null) { list.setSelectedValue(sel, true); fill(sel); }
    }

    private void loadVersions() {
        final boolean all = snaps.isSelected();
        new Thread(() -> {
            final List<VersionManager.Entry> l = VersionManager.list(all);
            SwingUtilities.invokeLater(() -> {
                version.removeAllItems();
                version.addItem(new Item("latest", "Última versión (release)"));
                for (VersionManager.Entry e : l) version.addItem(new Item(e.id, e.id));
                if (cur != null) selectVersion(cur.mcVersion);
            });
        }, "versions").start();
    }

    private void selectVersion(String id) {
        for (int i = 0; i < version.getItemCount(); i++) if (version.getItemAt(i).id.equals(id)) { version.setSelectedIndex(i); return; }
        version.addItem(new Item(id, id));
        version.setSelectedIndex(version.getItemCount() - 1);
    }

    private void fill(Instance i) {
        cur = i;
        name.setText(i.name);
        selectVersion(i.mcVersion);
        loader.setSelectedIndex(Instance.FABRIC.equals(i.loader) ? 1 : Instance.QUILT.equals(i.loader) ? 2 : Instance.FORGE.equals(i.loader) ? 3 : Instance.NEOFORGE.equals(i.loader) ? 4 : 0);
        ramAuto.setSelected(i.ramMb <= 0);
        ram.setValue(i.ramMb > 0 ? i.ramMb : Optimizer.autoRamMb());
        ram.setEnabled(i.ramMb > 0);
        java.setText(i.java);
        profile.setSelectedIndex(Instance.P_SAVER.equals(i.profile) ? 1 : Instance.P_NONE.equals(i.profile) ? 2 : 0);
        perf.setSelected(i.optimizeMods);
        perf.setEnabled(!Instance.VANILLA.equals(i.loader));
        jvm.setText(i.jvmArgs);
        status.setText(" ");
    }

    private void create() {
        String n = JOptionPane.showInputDialog(this, "Nombre de la nueva instalación:", "Nueva instalación", JOptionPane.PLAIN_MESSAGE);
        if (n == null || n.trim().isEmpty()) return;
        cur = app.im.create(n.trim());
        app.fireInstances();
    }

    private void save() {
        if (cur == null) return;
        String oldLoader = cur.loader, oldMc = cur.mcVersion;
        cur.name = name.getText().trim().isEmpty() ? cur.name : name.getText().trim();
        Item it = (Item) version.getSelectedItem();
        if (it != null) cur.mcVersion = it.id;
        int li = loader.getSelectedIndex();
        cur.loader = li == 1 ? Instance.FABRIC : li == 2 ? Instance.QUILT : li == 3 ? Instance.FORGE : li == 4 ? Instance.NEOFORGE : Instance.VANILLA;
        cur.ramMb = ramAuto.isSelected() ? 0 : ((Number) ram.getValue()).intValue();
        cur.java = java.getText().trim();
        cur.profile = profile.getSelectedIndex() == 1 ? Instance.P_SAVER : profile.getSelectedIndex() == 2 ? Instance.P_NONE : Instance.P_BALANCED;
        cur.jvmArgs = jvm.getText().trim();
        cur.optimizeMods = perf.isSelected() && !Instance.VANILLA.equals(cur.loader);
        if (!cur.loader.equals(oldLoader)) { cur.loaderProfileId = ""; cur.modsOptimized = false; }
        if (!cur.mcVersion.equals(oldMc)) cur.modsOptimized = false;
        app.im.save(cur);
        app.fireInstances();
        status.setText("Guardado.");
    }

    private void delete() {
        if (cur == null) return;
        if (JOptionPane.showConfirmDialog(this, "¿Eliminar «" + cur.name + "» con todos sus mundos y mods?", "Eliminar",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        try { app.im.delete(cur); } catch (Exception e) { JOptionPane.showMessageDialog(this, e.getMessage()); }
        cur = null;
        app.im.ensureDefault();
        app.fireInstances();
    }

    // ------------------------------------------------------------------ OptiFine
    private void optifine() {
        if (cur == null) return;
        final Instance inst = cur;
        if (!Instance.VANILLA.equals(inst.loader) && !Instance.FORGE.equals(inst.loader)) {
            JOptionPane.showMessageDialog(this, "OptiFine funciona con Vanilla o con Forge. En Fabric, Quilt y NeoForge usa Sodium (activa «mods de rendimiento»).", "OptiFine", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        final String mc = "latest".equals(inst.mcVersion) ? VersionManager.latestRelease() : inst.mcVersion;
        Object[] opts = {"Abrir la página de descargas", "Ya lo descargué…", "Cancelar"};
        int r;
        do {
            r = JOptionPane.showOptionDialog(this,
                    "<html><div style='width:380px'>OptiFine no se puede descargar automáticamente (su licencia no lo permite).<br><br>"
                    + "1) Abre su página oficial y baja la versión para <b>Minecraft " + mc + "</b>.<br>"
                    + "2) Pulsa «Ya lo descargué…» y elige el archivo .jar.<br><br>"
                    + (Instance.FORGE.equals(inst.loader) ? "Con Forge se copiará a la carpeta de mods." : "Se abrirá el instalador oficial de OptiFine: solo pulsa «Install».")
                    + "</div></html>", "OptiFine", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opts, opts[0]);
            if (r == 0) {
                try { Desktop.getDesktop().browse(new java.net.URI(OptiFine.PAGE)); } catch (Exception ex) { JOptionPane.showMessageDialog(this, OptiFine.PAGE); }
            }
        } while (r == 0);
        if (r != 1) return;

        JFileChooser fc = new JFileChooser(new File(System.getProperty("user.home"), "Downloads"));
        fc.setDialogTitle("Elige el .jar de OptiFine");
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("OptiFine (*.jar)", "jar"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        final Path jar = fc.getSelectedFile().toPath();
        String[] info = OptiFine.inspect(jar);
        if (info == null) { JOptionPane.showMessageDialog(this, "Ese archivo no parece un OptiFine (debe llamarse OptiFine_<versión>_HD_U_…jar)."); return; }
        if (!info[0].equals(mc)) { JOptionPane.showMessageDialog(this, "Ese OptiFine es para Minecraft " + info[0] + " y la instalación usa " + mc + ".\nElige el archivo correcto o cambia la versión de la instalación."); return; }

        status.setText("Instalando OptiFine…");
        new Thread(() -> {
            try {
                if (Instance.FORGE.equals(inst.loader)) {
                    OptiFine.installForForge(inst, jar);
                    app.log("OptiFine copiado a la carpeta de mods de " + inst.name);
                    SwingUtilities.invokeLater(() -> status.setText("OptiFine instalado en la carpeta de mods."));
                } else {
                    Installer ins = new Installer();
                    java.util.Map<String, Object> van = ins.install(mc, (m, f) -> { });
                    int need = (int) zx.launcher.util.Json.num(zx.launcher.util.Json.map(van.get("javaVersion")), "majorVersion", 8);
                    String j = JavaManager.resolve(inst.java, app.st.getString("java", ""), need, (m, f) -> SwingUtilities.invokeLater(() -> status.setText(m)));
                    final String id = OptiFine.installVanilla(mc, j, jar, app::log);
                    inst.mcVersion = id;
                    inst.loaderProfileId = "";
                    app.im.save(inst);
                    app.fireInstances();
                    SwingUtilities.invokeLater(() -> status.setText("OptiFine instalado: " + id));
                }
            } catch (Exception ex) {
                final String m = String.valueOf(ex.getMessage());
                app.log("OptiFine: " + m);
                SwingUtilities.invokeLater(() -> { status.setText(" "); JOptionPane.showMessageDialog(InstancesPanel.this, m, "OptiFine", JOptionPane.ERROR_MESSAGE); });
            }
        }, "optifine").start();
    }
}
