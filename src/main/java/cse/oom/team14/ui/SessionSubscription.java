package cse.oom.team14.ui;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationRegistry;
import cse.oom.team14.notification.Recipient;
import cse.oom.team14.notification.Subscription;
import java.util.function.Consumer;

/** 현재 로그인 회원의 알림 구독을 관리한다. */
final class SessionSubscription {
    private final NotificationRegistry registry;
    private Member member;
    private Subscription subscription;

    SessionSubscription(NotificationRegistry registry) {
        if (registry == null) throw new IllegalArgumentException("registry must not be null");
        this.registry = registry;
    }

    Member member() {
        return member;
    }

    void change(Member next, Consumer<Notification> onNotification) {
        if (onNotification == null) throw new IllegalArgumentException("onNotification must not be null");
        close();
        member = next;
        if (next == null) return;
        Recipient recipient = next.isAdmin()
                ? Recipient.admin() : Recipient.member(next.getMemberId());
        subscription = registry.subscribe(recipient, onNotification::accept);
    }

    void close() {
        if (subscription != null) {
            subscription.close();
            subscription = null;
        }
        member = null;
    }
}
