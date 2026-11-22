package cse.oom.team14.notification;

import java.io.Serializable;

public sealed interface Recipient extends Serializable {
    record Member(String memberId) implements Recipient {
        public Member {
            if (memberId == null || memberId.isBlank()) {
                throw new IllegalArgumentException("회원 ID가 필요합니다.");
            }
        }

        @Override
        public boolean accepts(NotificationType type) {
            return type != NotificationType.LOW_STOCK;
        }
    }

    enum Admin implements Recipient {
        INSTANCE;

        @Override
        public boolean accepts(NotificationType type) {
            return type == NotificationType.LOW_STOCK;
        }

        @Override
        public boolean isAdmin() {
            return true;
        }
    }

    boolean accepts(NotificationType type);

    default boolean isAdmin() { return false; }

    static Recipient member(String memberId) {
        return new Member(memberId);
    }

    static Recipient admin() {
        return Admin.INSTANCE;
    }
}
