package cse.oom.team14.notification;

import cse.oom.team14.core.event.ListenerList;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/** 구독자에게 알림을 발행하는 Subject 구현이다. */
public final class NotificationSubject implements NotificationPublisher, NotificationRegistry {
    private static final Logger LOG = Logger.getLogger(NotificationSubject.class.getName());

    private record SubscriptionRecord(Recipient recipient, NotificationObserver observer) { }

    private final ListenerList<SubscriptionRecord> subscriptions = new ListenerList<>();

    @Override
    public Subscription subscribe(Recipient recipient, NotificationObserver observer) {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(observer, "observer");
        SubscriptionRecord record = new SubscriptionRecord(recipient, observer);
        subscriptions.add(record);
        return new Subscription() {
            private volatile boolean closed;

            @Override
            public void close() {
                if (closed) return;
                closed = true;
                subscriptions.remove(record);
            }
        };
    }

    @Override
    public void publish(Notification notification) {
        Objects.requireNonNull(notification, "notification");
        int matched = subscriptions.fire(
                record -> record.recipient().equals(notification.recipient()),
                record -> record.observer().onNotification(notification),
                (record, failure) -> LOG.log(Level.WARNING,
                        "알림 전달 실패: " + notification.type(), failure));
        if (matched == 0) {
            LOG.log(Level.INFO, "구독 중인 수신자가 없어 보류된 알림: {0}", notification.type());
        }
    }
}
