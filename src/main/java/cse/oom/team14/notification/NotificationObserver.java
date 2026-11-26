package cse.oom.team14.notification;

@FunctionalInterface

/** 알림을 받는 Observer 콜백 계약이다. */
public interface NotificationObserver {
    void onNotification(Notification notification);
}
