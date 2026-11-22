package cse.oom.team14.notification;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

public record Notification(String id, NotificationType type, Recipient recipient, Instant occurredAt, String message)
        implements Serializable {
    private static final long serialVersionUID = 1L;

    public Notification {
        if (id == null || id.isBlank() || message == null || message.isBlank()) {
            throw new IllegalArgumentException("알림 ID와 내용이 필요합니다.");
        }
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (!recipient.accepts(type)) {
            throw new IllegalArgumentException("이 알림은 해당 수신자에게 전달할 수 없습니다.");
        }
    }

    public boolean isForAdmin() {
        return recipient.isAdmin();
    }
}
