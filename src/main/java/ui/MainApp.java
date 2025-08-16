package ui;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;

public class MainApp {
    public static void main(String[] args) {
        FlatLightLaf.setup();
        SwingUtilities.invokeLater(() -> {
            new MainFrame().setVisible(true);
        });
    }
}

