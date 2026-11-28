package zx.launcher.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;

/** Consola: registro de todo lo que hace el launcher y la salida del juego. */
final class ConsolePanel extends JPanel {
    private final JTextArea area = new JTextArea();

    ConsolePanel(final App app) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(new EmptyBorder(8, 8, 4, 8));
        add(Theme.label("Consola", 24, Font.BOLD, Theme.TEXT), BorderLayout.NORTH);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setOpaque(false);
        area.setForeground(Theme.TEXT);
        area.setText(app.logText());
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(null);
        sp.setViewportBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        RoundPanel box = new RoundPanel(new BorderLayout(), Theme.CARD, 28);
        box.setBorder(new EmptyBorder(14, 16, 14, 16));
        box.add(sp);
        add(box);
        FlatButton copy = new FlatButton("Copiar todo", FlatButton.Kind.TONAL), clear = new FlatButton("Limpiar", FlatButton.Kind.OUTLINED);
        copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(area.getText()), null));
        clear.addActionListener(e -> { app.clearLog(); area.setText(""); });
        JPanel b = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        b.setOpaque(false);
        b.add(copy); b.add(clear);
        add(b, BorderLayout.SOUTH);
        app.setLogSink(s -> SwingUtilities.invokeLater(() -> { area.append(s + "\n"); area.setCaretPosition(area.getDocument().getLength()); }));
    }
}
