package cse.oom.team14.notification;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ReservationSubject {
    private static final Logger LOG = Logger.getLogger(ReservationSubject.class.getName());

    private record Subscription(String memberId, Object observer, Consumer<Notification> receiver) {
    }

    private final CopyOnWriteArrayList<Subscription> subscriptions = new CopyOnWriteArrayList<>();

    public Runnable subscribeMember(String memberId, UserObserver observer) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        Objects.requireNonNull(observer, "observer");
        return subscribe(memberId, observer, observer::onNotification);
    }

    public Runnable subscribeAdmin(AdminObserver observer) {
        Objects.requireNonNull(observer, "observer");
        return subscribe(null, observer, observer::onNotification);
    }

    private synchronized Runnable subscribe(String memberId, Object observer, Consumer<Notification> receiver) {
        for (Subscription existing : subscriptions) {
            if (Objects.equals(existing.memberId(), memberId) && existing.observer() == observer) {
                return () -> subscriptions.remove(existing);
            }
        }
        Subscription subscription = new Subscription(memberId, observer, receiver);
        subscriptions.add(subscription);
        return () -> subscriptions.remove(subscription);
    }

    /** Publishes an already saved inbox entry. */
    public void publish(Notification notification) {
        boolean matched = false;
        for (Subscription subscription : subscriptions) {
            if (!Objects.equals(subscription.memberId(), notification.memberId())) continue;
            matched = true;
            try {
                subscription.receiver().accept(notification);
            } catch (RuntimeException ex) {
                LOG.log(Level.WARNING, "알림 전달 실패: " + notification.type(), ex);
            }
        }
        if (!matched) LOG.log(Level.INFO, "접속 중인 수신자가 없어 보관한 알림: {0}", notification.type());
    }
}
