package cse.oom.team14.notification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotificationSubjectTest {
    @Test
    void filtersRecipientsAndIsolatesFailuresAndClosedSubscriptions() {
        NotificationSubject subject = new NotificationSubject();
        List<Notification> memberA = new ArrayList<>();
        List<Notification> memberB = new ArrayList<>();
        List<Notification> admin = new ArrayList<>();
        subject.subscribeMember("A", event -> { throw new IllegalStateException("observer failed"); });
        Subscription unregisterFirst = subject.subscribeMember("A", memberA::add);
        subject.subscribeMember("A", memberA::add);
        subject.subscribeMember("B", memberB::add);
        subject.subscribeAdmin(admin::add);

        Notification reservation = new Notification("one", NotificationType.RESERVATION_CONFIRMED,
                Recipient.member("A"), Instant.EPOCH, "예약 완료");
        Notification stock = new Notification("two", NotificationType.LOW_STOCK,
                Recipient.Admin.INSTANCE, Instant.EPOCH, "재고 부족");
        subject.publish(reservation);
        subject.publish(stock);
        unregisterFirst.close();
        subject.publish(reservation);

        assertEquals(3, memberA.size());
        assertTrue(memberB.isEmpty());
        assertEquals(List.of(stock), admin);
    }

    @Test
    void subscriptionsHaveIndependentRemovalHandles() {
        NotificationSubject subject = new NotificationSubject();
        List<Notification> received = new ArrayList<>();
        Subscription first = subject.subscribe(Recipient.member("A"), received::add);
        subject.subscribe(Recipient.member("A"), received::add);

        Notification notification = new Notification("one", NotificationType.RESERVATION_CONFIRMED,
                Recipient.member("A"), Instant.EPOCH, "예약 완료");
        subject.publish(notification);
        first.close();
        subject.publish(notification);

        assertEquals(3, received.size());
    }

    @Test
    void notificationTypeOwnsTheRecipientAudiencePolicy() {
        assertTrue(NotificationType.LOW_STOCK.isAdminOnly());
        assertFalse(NotificationType.RESERVATION_CONFIRMED.isAdminOnly());
        assertTrue(Recipient.Admin.INSTANCE.accepts(NotificationType.LOW_STOCK));
        assertFalse(Recipient.Admin.INSTANCE.accepts(NotificationType.RESERVATION_CONFIRMED));
        assertTrue(Recipient.member("A").accepts(NotificationType.RESERVATION_CONFIRMED));
        assertFalse(Recipient.member("A").accepts(NotificationType.LOW_STOCK));
    }

    @Test
    void notificationAndSubscriptionUseTheSameRecipientValue() {
        Notification member = new Notification("one", NotificationType.RESERVATION_CONFIRMED,
                Recipient.member("A"), Instant.EPOCH, "예약 완료");
        Notification admin = new Notification("two", NotificationType.LOW_STOCK,
                Recipient.Admin.INSTANCE, Instant.EPOCH, "재고 부족");

        assertEquals(new Recipient.Member("A"), member.recipient());
        assertEquals(Recipient.Admin.INSTANCE, admin.recipient());
        assertTrue(member.recipient() instanceof Recipient.Member);
        assertTrue(admin.recipient() instanceof Recipient.Admin);
    }
}
