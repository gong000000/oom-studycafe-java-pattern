package cse.oom.team14.notification;

/** 알림 발행 계약이다. */
public interface NotificationPublisher {
    void publish(Notification notification);
}
