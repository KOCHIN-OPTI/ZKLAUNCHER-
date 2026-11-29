package zx.launcher.ui;

import zx.launcher.core.Updates;
import zx.launcher.core.Version;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class AboutPanel extends JPanel {
    AboutPanel(final App app) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(new EmptyBorder(8, 8, 4, 8));
        add(Theme.label("Acerca de", 24, Font.BOLD, Theme.TEXT), BorderLayout.NORTH);
        String sub = Theme.hex(Theme.SUB), tx = Theme.hex(Theme.TEXT);
        JLabel l = new JLabel("<html><div style='width:520px;color:" + tx + "'>"
                + "<h1>ZXLauncher " + Version.current() + "</h1>"
                + "<p>Launcher no oficial de Minecraft Java Edition. <b>No está afiliado con Mojang ni con Microsoft.</b> "
                + "Minecraft es una marca de Mojang Synergies AB.</p><br>"
                + "<p style='color:" + sub + "'>El juego se descarga desde los servidores oficiales de Mojang en tu equipo. "
                + "Los mods vienen de Modrinth y CurseForge, las cuentas con skins de Ely.by, "
                + "Java de Eclipse Temurin (Adoptium), y Fabric, Quilt, Forge y NeoForge de sus fuentes oficiales. "
                + "OptiFine lo descargas tú desde su página oficial.</p></div></html>");
        l.setVerticalAlignment(SwingConstants.TOP);

        FlatButton check = new FlatButton("Buscar actualizaciones", true);
        check.setEnabled(!"dev".equals(Version.current()));
        check.addActionListener(e -> UpdateFlow.check(app, this, false));
        JLabel hint = Theme.label("dev".equals(Version.current()) ? "Esta copia es de desarrollo; no busca actualizaciones." :
                (Updates.canSelfUpdate() ? "Se actualiza sola desde los Releases de GitHub." : "Esta copia no se puede reemplazar sola; te llevará a la página de descargas."), 12, Font.PLAIN, Theme.SUB);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        row.setOpaque(false);
        row.add(check);
        row.add(hint);

        RoundPanel box = new RoundPanel(new BorderLayout(0, 14), Theme.CARD, 28);
        box.setBorder(new EmptyBorder(16, 20, 16, 20));
        box.add(l);
        box.add(row, BorderLayout.SOUTH);
        add(box);
    }
}
