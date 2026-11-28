package zx.launcher.ui;

import zx.launcher.core.ElyAuth;
import zx.launcher.util.Os;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

/** Ajustes simples: tema, color, Java global, fondo. Lo técnico (claves) queda escondido en «Avanzado». */
final class SettingsPanel extends JPanel {
    SettingsPanel(final App app) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(new EmptyBorder(8, 8, 4, 8));
        add(Theme.label("Ajustes", 24, Font.BOLD, Theme.TEXT), BorderLayout.NORTH);

        String t = app.st.getString("theme", "dark");
        final Chip dark = new Chip("Oscuro"), light = new Chip("Claro (nativo)");
        ButtonGroup tg = new ButtonGroup();
        tg.add(dark); tg.add(light);
        (("light".equals(t) || "system".equals(t)) ? light : dark).setSelected(true);
        JPanel themeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        themeRow.setOpaque(false);
        themeRow.add(dark); themeRow.add(light);

        final Chip[] acc = new Chip[Theme.ACCENTS.length];
        ButtonGroup ag = new ButtonGroup();
        JPanel accRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        accRow.setOpaque(false);
        String cur = app.st.getString("accent", "green");
        for (int i = 0; i < acc.length; i++) {
            acc[i] = new Chip(Theme.ACCENT_LABELS[i]);
            ag.add(acc[i]);
            accRow.add(acc[i]);
            if (Theme.ACCENTS[i].equals(cur)) acc[i].setSelected(true);
        }
        if (ag.getSelection() == null) acc[0].setSelected(true);

        final JTextField java = Theme.field(app.st.getString("java", ""), 26);
        final JTextField bg = Theme.field(app.st.getString("background", ""), 26);
        final JTextField cid = Theme.field(app.st.getString("elyClientId", ""), 26);
        final RoundField.Password sec = new RoundField.Password(app.st.getString("elyClientSecret", ""), 26);
        final JTextField cf = Theme.field(app.st.getString("curseKey", ""), 26);
        JTextField redirect = Theme.field(ElyAuth.REDIRECT, 26);
        redirect.setEditable(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 4, 6, 10);
        c.anchor = GridBagConstraints.WEST;
        int r = 0;
        r = row(form, c, r, "Tema", themeRow);
        r = row(form, c, r, "Color", accRow);
        r = row(form, c, r, "Java global (vacío = automático)", withBrowse(java, false));
        r = row(form, c, r, "Imagen de fondo de «Jugar»", withBrowse(bg, true));
        c.gridx = 0; c.gridy = r++; c.gridwidth = 2;
        c.insets = new Insets(18, 4, 4, 10);
        form.add(Theme.label("Avanzado (normalmente solo lo toca quien compila el launcher)", 12, Font.BOLD, Theme.SUB), c);
        c.gridwidth = 1; c.insets = new Insets(6, 4, 6, 10);
        r = row(form, c, r, "Ely.by Client ID", cid);
        r = row(form, c, r, "Ely.by Client Secret", sec);
        r = row(form, c, r, "CurseForge API key", cf);
        r = row(form, c, r, "Redirect URI de Ely.by", redirect);

        FlatButton save = new FlatButton("Guardar", true), open = new FlatButton("Abrir carpeta de datos", FlatButton.Kind.TONAL);
        save.addActionListener(e -> {
            app.st.set("theme", light.isSelected() ? "light" : "dark");
            for (int i = 0; i < acc.length; i++) if (acc[i].isSelected()) app.st.set("accent", Theme.ACCENTS[i]);
            app.st.set("java", java.getText().trim());
            app.st.set("background", bg.getText().trim());
            app.st.set("elyClientId", cid.getText().trim());
            app.st.set("elyClientSecret", new String(sec.getPassword()).trim());
            app.st.set("curseKey", cf.getText().trim());
            app.st.save();
            app.fireSettings();
            JOptionPane.showMessageDialog(this, "Ajustes guardados. El tema y el color nuevos se aplican al reiniciar.");
        });
        open.addActionListener(e -> {
            try { Desktop.getDesktop().open(new File(Os.base().toString())); }
            catch (Exception ex) { JOptionPane.showMessageDialog(this, Os.base().toString()); }
        });
        JPanel b = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        b.setOpaque(false);
        b.add(save); b.add(open);

        TrackingPanel wrap = new TrackingPanel();
        wrap.add(form, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(wrap);
        sp.setBorder(null);
        sp.setViewportBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        RoundPanel box = new RoundPanel(new BorderLayout(0, 10), Theme.CARD, 28);
        box.setBorder(new EmptyBorder(16, 18, 14, 18));
        box.add(sp);
        box.add(b, BorderLayout.SOUTH);
        add(box);
    }

    private JComponent withBrowse(final JTextField f, final boolean images) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.add(f);
        FlatButton b = new FlatButton("Examinar…", FlatButton.Kind.TONAL);
        b.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileSelectionMode(images ? JFileChooser.FILES_ONLY : JFileChooser.FILES_AND_DIRECTORIES);
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) f.setText(fc.getSelectedFile().getAbsolutePath());
        });
        p.add(b, BorderLayout.EAST);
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
}
