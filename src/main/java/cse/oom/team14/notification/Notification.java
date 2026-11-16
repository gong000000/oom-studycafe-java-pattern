package cse.oom.team14.notification;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

public record Notification(String id, NotificationType type, String memberId, Instant occurredAt, String message)
        implements Serializable {
    private static final long serialVersionUID = 1L;

    public boolean isForAdmin() {
        return memberId == null;
    }

    public Recipient recipient() {
        return isForAdmin() ? Recipient.Admin.INSTANCE : new Recipient.Member(memberId);
    }

    public Notification {
        if (id == null || id.isBlank() || message == null || message.isBlank()) {
            throw new IllegalArgumentException("알림 ID와 내용이 필요합니다.");
        }
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(occurredAt, "occurredAt");
        if (type == NotificationType.LOW_STOCK ? memberId != null : memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("알림 종류에 맞는 수신자가 필요합니다.");
        }
    }
}
