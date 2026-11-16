package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationType;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.seat.model.SeatLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CafeSessionTest {
    private interface SessionTest {
        void run(CafeSession session, FileDataStore store) throws Exception;
    }

    private void withTempSession(SessionTest test) throws Exception {
        Path dir = Files.createTempDirectory("studycafe-session");
        try {
            FileDataStore store = new FileDataStore(dir);
            test.run(CafeSession.open(store, SeatLayout.standard()), store);
        } finally {
            if (Files.exists(dir)) {
                try (var paths = Files.walk(dir)) {
                    paths.sorted(java.util.Comparator.reverseOrder()).forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
                }
            }
        }
    }

    @Test
    void anEmptyStoreStartsWithTheDefaultLayout() throws Exception {
        withTempSession((session, store) -> {
            assertEquals(12, session.seats().size());
            assertTrue(session.seats().get(0).isEmpty());
        });
    }

    @Test
    void savedDataIsRestoredOnTheNextOpen() throws Exception {
        withTempSession((session, store) -> {
            session.seats().get(0).reserve();
            session.save();

            CafeSession reopened = CafeSession.open(store, SeatLayout.standard());

            assertEquals("예약", reopened.seats().get(0).getStateName());
            assertEquals(12, reopened.seats().size());
        });
    }

    @Test
    void notificationsCanBeClearedForTheLoggedInRecipient() throws Exception {
        withTempSession((session, store) -> {
            Member member = new Member("m1", "회원", "010");
            session.commit(List.of(
                    new Notification("n1", NotificationType.RESERVATION_CONFIRMED, "m1", Instant.now(), "예약"),
                    new Notification("n2", NotificationType.LOW_STOCK, null, Instant.now(), "재고")));

            session.clearNotifications(member);

            assertTrue(session.notificationsForMember("m1").isEmpty());
            assertEquals(1, session.adminNotifications().size());
            assertTrue(CafeSession.open(store, SeatLayout.standard()).notificationsForMember("m1").isEmpty());
        });
    }

    @Test
    void stockCanBeAdjustedAndIsRestored() throws Exception {
        withTempSession((session, store) -> {
            session.inventory().replace(Map.of(Drink.LATTE, 7));
            session.save();

            assertEquals(7, session.stock().get(Drink.LATTE));
            assertEquals(7, CafeSession.open(store, SeatLayout.standard()).stock().get(Drink.LATTE));
        });
    }

    @Test
    void theCommandLogIsReadThroughTheSession() throws Exception {
        withTempSession((session, store) -> {
            store.appendCommandLog("EXECUTE | 1F A-1 — 예약");

            assertEquals(1, session.commandLog().size());
        });
    }
}
