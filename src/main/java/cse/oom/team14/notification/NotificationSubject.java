package cse.oom.team14.notification;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class NotificationSubject implements NotificationPublisher, NotificationRegistry {
    private static final Logger LOG = Logger.getLogger(NotificationSubject.class.getName());

    private record SubscriptionRecord(Recipient recipient, NotificationObserver observer) { }

    private final CopyOnWriteArrayList<SubscriptionRecord> subscriptions = new CopyOnWriteArrayList<>();

    @Override
    public Subscription subscribe(Recipient recipient, NotificationObserver observer) {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(observer, "observer");
        SubscriptionRecord record = new SubscriptionRecord(recipient, observer);
        subscriptions.add(record);
        return new Subscription() {
            private boolean closed;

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
        boolean matched = false;
        for (SubscriptionRecord subscription : subscriptions) {
            if (!subscription.recipient().equals(notification.recipient())) continue;
            matched = true;
            try {
                subscription.observer().onNotification(notification);
            } catch (RuntimeException ex) {
                LOG.log(Level.WARNING, "알림 전달 실패: " + notification.type(), ex);
            }
        }
        if (!matched) LOG.log(Level.INFO, "접속 중인 수신자가 없어 보관한 알림: {0}", notification.type());
    }
}
