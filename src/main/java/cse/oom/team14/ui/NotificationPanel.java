package cse.oom.team14.ui;

import cse.oom.team14.notification.Notification;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.ZoneId;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** 수신자별 알림 목록을 보여 준다. */
final class NotificationPanel extends JPanel {
    private final JLabel status = new JLabel(" ");
    private final JTextArea area = textArea();
    private final JButton clear = new JButton("알림 지우기");

    NotificationPanel(ZoneId zone, Runnable onClear) {
        super(new BorderLayout(4, 4));
        if (zone == null) throw new IllegalArgumentException("zone must not be null");
        if (onClear == null) throw new IllegalArgumentException("onClear must not be null");
        this.zone = zone;
        setBorder(BorderFactory.createTitledBorder("알림"));
        JPanel header = new JPanel(new BorderLayout(4, 4));
        header.add(status, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        actions.add(clear);
        header.add(actions, BorderLayout.EAST);
        clear.addActionListener(e -> onClear.run());
        add(header, BorderLayout.NORTH);
        add(new JScrollPane(area), BorderLayout.CENTER);
        setClearEnabled(false);
    }

    private final ZoneId zone;

    void setNotifications(List<Notification> notifications) {
        if (notifications == null || notifications.isEmpty()) {
            area.setText("새 알림이 없습니다.");
            return;
        }
        StringBuilder message = new StringBuilder();
        for (Notification notification : notifications.reversed()) {
            message.append(formatTime(notification)).append("  ")
                    .append(notification.message()).append('\n');
        }
        area.setText(message.toString());
        area.setCaretPosition(0);
    }

    void setStatus(String text) {
        status.setText(text == null || text.isBlank() ? " " : text);
    }

    void setClearEnabled(boolean enabled) {
        clear.setEnabled(enabled);
    }

    private String formatTime(Notification notification) {
        return BookingBar.STORE_TIME.format(notification.occurredAt().atZone(zone));
    }

    private static JTextArea textArea() {
        JTextArea area = new JTextArea(10, 45);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }
}
