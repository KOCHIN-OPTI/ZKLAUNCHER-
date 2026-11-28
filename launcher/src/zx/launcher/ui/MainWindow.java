package zx.launcher.ui;

import javax.swing.*;
import java.awt.*;

public final class MainWindow extends JFrame {
    public MainWindow(App app) {
        super("ZXLauncher");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(new MainPanel(app));
        setSize(1040, 660);
        setMinimumSize(new Dimension(820, 560));
        setLocationRelativeTo(null);
    }
}
