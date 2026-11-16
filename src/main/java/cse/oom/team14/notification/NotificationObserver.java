package cse.oom.team14.notification;

@FunctionalInterface
public interface NotificationObserver {
    void onNotification(Notification notification);
}
