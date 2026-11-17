package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.member.model.MemberService;
import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationType;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.SeatLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
            Notification confirmation =
                    new Notification("n1", NotificationType.RESERVATION_CONFIRMED, "m1", Instant.now(), "예약");
            session.commit(List.of(
                    confirmation,
                    new Notification("n2", NotificationType.LOW_STOCK, null, Instant.now(), "재고")));

            session.clearNotifications(member);

            assertTrue(session.notificationsForMember("m1").isEmpty());
            CafeSession reopened = CafeSession.open(store, SeatLayout.standard());
            assertTrue(reopened.hasNotification(confirmation.id()));
            assertTrue(reopened.commit(List.of(confirmation)).isEmpty());
            assertTrue(reopened.notificationsForMember("m1").isEmpty());
            assertEquals(1, reopened.adminNotifications().size());
        });
    }

    @Test
    void failedClearLeavesTheInboxUnchanged() throws Exception {
        withTempSession((session, store) -> {
            Member member = new Member("m1", "회원", "010");
            Notification confirmation =
                    new Notification("n1", NotificationType.RESERVATION_CONFIRMED, "m1", Instant.now(), "예약");
            session.commit(List.of(confirmation));
            CafeSession.open(store, SeatLayout.standard()).save();

            assertThrows(DataStore.StaleRevisionException.class, () -> session.clearNotifications(member));
            assertEquals(List.of(confirmation), session.notificationsForMember("m1"));
            assertEquals(List.of(confirmation), CafeSession.open(store, SeatLayout.standard()).notificationsForMember("m1"));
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

    @Test
    void activatedLegacyMemberCanLogInImmediatelyWithTheSameIdAndKeepsDataAfterRestart() throws Exception {
        withTempSession((unused, store) -> {
            Member legacy = new Member("legacy", null, "010-0000-0000");
            store.saveMembers(List.of(legacy));
            var session = CafeSession.open(store, SeatLayout.standard());
            var members = new MemberService(session::members);
            char[] password = "member-passphrase".toCharArray();
            Member admin = session.members().bootstrapAdministrator("manager", "manager-passphrase".toCharArray())
                    .orElseThrow();
            var seat = session.seats().getFirst();
            seat.reserve();
            Instant start = Instant.parse("2026-11-17T00:00:00Z");
            var reservation = new Reservation("legacy", seat.getSeatKey(), new TimeRange(start, start.plusSeconds(3600)),
                    new Charge("hourly", "시간제", 3000));
            session.reservations().put(reservation);
            var notice = new Notification("legacy-notice", NotificationType.RESERVATION_CONFIRMED, "legacy", start, "예약 완료");
            session.inventory().replace(Map.of(Drink.LATTE, 7));
            session.commit(List.of(notice));

            assertThrows(IllegalArgumentException.class, () -> members.authenticate("legacy", password));
            session.activateLegacyMember(admin, "legacy", password);
            assertEquals("legacy", members.authenticate("legacy", password).getMemberId());

            var reopened = CafeSession.open(store, SeatLayout.standard());
            var activated = reopened.members().authenticate("legacy", password).orElseThrow();
            assertEquals(legacy.getName(), activated.getName());
            assertEquals(legacy.getPhone(), activated.getPhone());
            assertFalse(activated.isAdmin());
            assertEquals(List.of(reservation), reopened.reservations().all());
            assertEquals(List.of(notice), reopened.notificationsForMember("legacy"));
            assertEquals(7, reopened.stock().get(Drink.LATTE));
        });
    }

    @Test
    void activationRejectsUnauthorizedOrAlreadyActiveAccountsAndInvalidPasswords() throws Exception {
        withTempSession((session, store) -> {
            char[] password = "member-passphrase".toCharArray();
            var legacy = new Member("legacy", "기존 회원", "010-0000-0000");
            var active = Member.registered("active", "회원", "010-0000-0001", password);
            session.members().register(legacy);
            session.members().register(active);
            Member admin = session.members().bootstrapAdministrator("manager", password).orElseThrow();
            Member otherAdmin = new MemberRegistry().bootstrapAdministrator("manager", password).orElseThrow();

            assertThrows(IllegalStateException.class, () -> session.activateLegacyMember(active, "legacy", password));
            assertThrows(IllegalStateException.class, () -> session.activateLegacyMember(otherAdmin, "legacy", password));
            assertThrows(IllegalStateException.class, () -> session.activateLegacyMember(admin, "active", password));
            assertThrows(IllegalStateException.class, () -> session.activateLegacyMember(admin, "manager", password));
            assertThrows(IllegalArgumentException.class,
                    () -> session.activateLegacyMember(admin, "legacy", "short".toCharArray()));
            assertSame(legacy, session.members().find("legacy").orElseThrow());
            assertTrue(store.loadOperationalSnapshot().isEmpty());
        });
    }

    @Test
    void failedActivationSaveRetainsTheOriginalRegistryAndMember() throws Exception {
        withTempSession((stale, store) -> {
            char[] password = "member-passphrase".toCharArray();
            var legacy = new Member("legacy", "기존 회원", "010-0000-0000");
            var registry = stale.members();
            Member admin = registry.bootstrapAdministrator("manager", password).orElseThrow();
            registry.register(legacy);
            stale.save();
            CafeSession.open(store, SeatLayout.standard()).save();

            assertThrows(DataStore.StaleRevisionException.class, () -> stale.activateLegacyMember(admin, "legacy", password));
            assertSame(registry, stale.members());
            assertSame(legacy, registry.find("legacy").orElseThrow());
            assertTrue(CafeSession.open(store, SeatLayout.standard()).members().authenticate("legacy", password).isEmpty());
        });
    }
}
