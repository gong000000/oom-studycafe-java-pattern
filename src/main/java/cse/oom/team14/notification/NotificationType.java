package cse.oom.team14.notification;

/** 알림 종류와 관리자 전용 여부를 정의한다. */
public enum NotificationType {
    RESERVATION_CONFIRMED(false),
    CHECK_IN_AVAILABLE(false),
    CHECK_OUT_REMINDER(false),
    SEAT_READY(false),
    LOW_STOCK(true);

    private final boolean adminOnly;

    NotificationType(boolean adminOnly) {
        this.adminOnly = adminOnly;
    }

    public boolean isAdminOnly() {
        return adminOnly;
    }
}
