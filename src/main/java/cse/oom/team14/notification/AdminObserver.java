package cse.oom.team14.notification;

@FunctionalInterface
public interface AdminObserver {
    void onNotification(Notification notification);
}
