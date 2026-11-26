package cse.oom.team14.notification;

import java.io.Serializable;

/** 알림 수신자(회원·관리자)를 표현한다. */
public sealed interface Recipient extends Serializable {
    record Member(String memberId) implements Recipient {
        public Member {
            if (memberId == null || memberId.isBlank()) {
                throw new IllegalArgumentException("회원 ID가 필요합니다.");
            }
        }

        @Override
        public boolean accepts(NotificationType type) {
            return !type.isAdminOnly();
        }
    }

    enum Admin implements Recipient {
        INSTANCE;

        @Override
        public boolean accepts(NotificationType type) {
            return type.isAdminOnly();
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
