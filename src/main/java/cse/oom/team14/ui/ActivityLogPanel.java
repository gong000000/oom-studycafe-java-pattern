package cse.oom.team14.ui;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Command 실행 기록을 보여 주는 패널이다. */
final class ActivityLogPanel extends JPanel {
    private final JTextArea area = textArea();
    private final JScrollPane scroll = new JScrollPane(area);

    ActivityLogPanel() {
        super(new BorderLayout());
        scroll.setBorder(BorderFactory.createTitledBorder("실행 기록"));
        add(scroll, BorderLayout.CENTER);
        add(new SeatLegendPanel(), BorderLayout.SOUTH);
    }

    void append(String message) {
        area.append(message + "\n");
        area.setCaretPosition(area.getDocument().getLength());
    }

    void clear() {
        area.setText("");
    }

    void setLogVisible(boolean visible) {
        scroll.setVisible(visible);
    }

    private static JTextArea textArea() {
        JTextArea area = new JTextArea(8, 28);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }
}
