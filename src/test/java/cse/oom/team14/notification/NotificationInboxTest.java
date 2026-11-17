package cse.oom.team14.notification;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationInboxTest {
    private static final Instant NOW = Instant.parse("2026-11-16T01:00:00Z");

    @Test
    void addingIsDeduplicatedAndDoesNotMutateTheOriginalInbox() {
        Notification notice = memberNotice("n1");
        NotificationInbox original = new NotificationInbox();

        NotificationInbox.AddResult result = original.addAll(List.of(notice, notice));

        assertEquals(List.of(notice), result.added());
        assertEquals(List.of(notice), result.inbox().notifications());
        assertTrue(original.isEmpty());
        assertFalse(result.inbox().isEmpty());
    }

    @Test
    void clearedIdsSuppressTheSameNotificationAfterARestart() {
        Notification notice = memberNotice("n1");
        NotificationInbox inbox = new NotificationInbox(List.of(), Set.of("n1"));

        NotificationInbox.AddResult result = inbox.addAll(List.of(notice));

        assertTrue(result.added().isEmpty());
        assertTrue(result.inbox().has("n1"));
        assertTrue(result.inbox().forMember("m1").isEmpty());
    }

    @Test
    void clearingOneRecipientKeepsOtherRecipientsAndCreatesTombstones() {
        Notification member = memberNotice("n1");
        Notification admin = new Notification("n2", NotificationType.LOW_STOCK,
                Recipient.Admin.INSTANCE, NOW, "재고 부족");
        NotificationInbox inbox = new NotificationInbox(List.of(member, admin), Set.of());

        NotificationInbox cleared = inbox.clearedFor(Recipient.member("m1"));

        assertTrue(cleared.forMember("m1").isEmpty());
        assertEquals(List.of(admin), cleared.forAdmin());
        assertTrue(cleared.clearedIds().contains("n1"));
        assertEquals(List.of(member, admin), inbox.notifications());
    }

    @Test
    void lowStockNotificationsRequireTheAdminRecipient() {
        assertThrows(IllegalArgumentException.class, () -> new Notification("n1",
                NotificationType.LOW_STOCK, Recipient.member("m1"), NOW, "재고 부족"));
        assertThrows(IllegalArgumentException.class, () -> new Notification("n2",
                NotificationType.RESERVATION_CONFIRMED, Recipient.Admin.INSTANCE, NOW, "예약"));
    }

    private static Notification memberNotice(String id) {
        return new Notification(id, NotificationType.RESERVATION_CONFIRMED,
                Recipient.member("m1"), NOW, "예약 완료");
    }
}
