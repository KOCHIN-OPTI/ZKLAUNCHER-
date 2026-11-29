package zx.launcher.ui;

import javax.swing.*;
import java.awt.*;

/** Panel que se ajusta al ancho del visor de un JScrollPane (así los formularios no se salen por la derecha). */
final class TrackingPanel extends JPanel implements Scrollable {
    TrackingPanel() { super(new BorderLayout()); setOpaque(false); }
    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 64; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}
