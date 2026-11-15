package cse.oom.team14.notification;

@FunctionalInterface
public interface UserObserver {
    void onNotification(Notification notification);
}
