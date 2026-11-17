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
        if (type == NotificationType.LOW_STOCK) {
            if (!(recipient instanceof Recipient.Admin)) {
                throw new IllegalArgumentException("재고 알림은 관리자에게만 전달됩니다.");
            }
        } else if (!(recipient instanceof Recipient.Member member) || member.memberId().isBlank()) {
            throw new IllegalArgumentException("회원 알림에는 회원 수신자가 필요합니다.");
        }
    }

    public boolean isForAdmin() {
        return recipient instanceof Recipient.Admin;
    }
}
