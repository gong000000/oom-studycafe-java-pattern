package cse.oom.team14;

import cse.oom.team14.ui.StudyCafeFrame;
import javax.swing.SwingUtilities;

public class StudyCafeApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            StudyCafeFrame frame = new StudyCafeFrame();
            frame.setSize(980, 560);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
