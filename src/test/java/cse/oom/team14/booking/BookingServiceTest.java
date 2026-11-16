package cse.oom.team14.booking;

import cse.oom.team14.seat.model.OpenSeatFactory;

import cse.oom.team14.common.command.CommandAction;
import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.common.command.CommitHook;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.NightDiscountDecorator;
import cse.oom.team14.pricing.NightPricingPolicy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.AwayState;
import cse.oom.team14.seat.state.CleaningState;
import cse.oom.team14.seat.state.OccupiedState;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {
    private static final PriceList PRICES = StandardPriceList.standard();
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-11-10T10:00:00Z"), ZoneId.of("Asia/Seoul"));

    private final CommandManager commandManager = new CommandManager();
    private final ReservationBook book = new ReservationBook();
    private final AtomicReference<Instant> now = new AtomicReference<>(CLOCK.instant());
    private final InstantSource time = now::get;
    private final BookingService service = new BookingService(new PricingService(List.of(
            new NightDiscountDecorator(new HourlyStrategy(PRICES),
                    new NightPricingPolicy(ZoneId.of("Asia/Seoul"), LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
            new PeriodPassStrategy(PRICES))), commandManager, book, time.withZone(CLOCK.getZone()));

    private static TicketSelection single(int hours) {
        return new TicketSelection.SingleUse(hours);
    }

    private Reservation reserve(Seat seat) {
        return service.reserve("m1", seat, 2, single(2));
    }

    @Test
    void periodIsBuiltFromTheInjectedClock() {
        assertEquals("2026-11-10T10:00:00Z", service.periodOf(2).start().toString());
        assertEquals("2026-11-10T12:00:00Z", service.periodOf(2).end().toString());
    }

    @Test
    void everySeatActionGoesThroughTheServiceAndIsUndoable() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(8, 1, 1);
        reserve(seat);
        service.checkIn(seat);
        service.goOut(seat);
        assertEquals("외출", seat.getStateName());
        service.back(seat);
        assertEquals("사용중", seat.getStateName());
        service.checkOut(seat);
        assertEquals("퇴실정리중", seat.getStateName());
        service.clean(seat);
        assertTrue(seat.isEmpty());
        assertEquals(6, commandManager.size());

        commandManager.undo();
        assertEquals("퇴실정리중", seat.getStateName());
        commandManager.undo();
        assertEquals("사용중", seat.getStateName());
    }

    @Test
    void aRejectedSeatActionIsNotRecorded() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(9, 1, 1);

        assertThrows(IllegalStateException.class, () -> service.goOut(seat));

        assertEquals(0, commandManager.size());
    }

    @Test
    void reservePricesTheTicketAndMovesTheSeatToReserved() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(3, 1, 1);

        Reservation reservation = reserve(seat);

        assertEquals(3_000, reservation.seatFeeWon());
        assertEquals("시간제", reservation.policyName());
        assertEquals("HOURLY", reservation.charge().strategyId());
        assertEquals("예약", seat.getStateName());
    }

    @Test
    void reserveKeepsTheSeatEmptyWhenThePricingRejectsTheRequest() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(4, 1, 1);

        assertThrows(RuntimeException.class, () -> service.reserve("m1", seat, 3, single(2)));

        assertTrue(seat.isEmpty());
        assertTrue(book.all().isEmpty());
    }

    @Test
    void reserveFailsWhenTheSeatIsAlreadyReserved() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(5, 1, 1);
        reserve(seat);

        assertThrows(IllegalStateException.class, () -> service.reserve("m2", seat, 2, single(2)));

        assertEquals("m1", service.find(seat).orElseThrow().memberId());
        assertEquals(1, commandManager.size());
    }

    @Test
    void cancelReleasesTheSeatAndDropsTheReservation() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(6, 1, 1);
        reserve(seat);

        service.cancel(seat);

        assertTrue(seat.isEmpty());
        assertTrue(service.find(seat).isEmpty());
    }

    @Test
    void findsTheReservationOfAReservedSeat() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(8, 1, 1);
        reserve(seat);

        assertEquals("1F/A/8", service.find(seat).orElseThrow().seatKey());
    }

    @Test
    void undoOfAReservationAlsoRemovesTheRecord() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(7, 1, 1);
        reserve(seat);

        commandManager.undo();

        assertTrue(seat.isEmpty());
        assertTrue(service.reservations().isEmpty());
    }

    @Test
    void redoOfAReservationRestoresSeatAndRecordTogether() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(7, 1, 1);
        Reservation made = reserve(seat);
        commandManager.undo();

        commandManager.redo();

        assertEquals("예약", seat.getStateName());
        assertEquals(made, service.find(seat).orElseThrow());
    }

    @Test
    void undoOfACancellationBringsTheRecordBack() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(9, 1, 1);
        Reservation made = reserve(seat);
        service.cancel(seat);

        commandManager.undo();

        assertEquals("예약", seat.getStateName());
        assertEquals(made, service.find(seat).orElseThrow());
    }

    @Test
    void resetSeatsClearsRecordsAndUndoRestoresThem() {
        Seat a = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        Seat b = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        reserve(a);
        service.reserve("m2", b, 2, single(2));

        service.resetSeats(List.of(a, b));

        assertTrue(a.isEmpty() && b.isEmpty());
        assertTrue(service.reservations().isEmpty());

        commandManager.undo();

        assertEquals("예약", a.getStateName());
        assertEquals("예약", b.getStateName());
        assertEquals(2, service.reservations().size());
    }

    @Test
    void checkInKeepsTheReservationRecordAndUndoRestoresTheSeat() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(10, 1, 1);
        Reservation made = reserve(seat);

        service.checkIn(seat);

        assertSame(OccupiedState.INSTANCE, seat.getState());
        assertEquals(made, service.find(seat).orElseThrow());

        commandManager.undo();

        assertEquals("예약", seat.getStateName());
        assertEquals(made, service.find(seat).orElseThrow());
    }

    @Test
    void aSeatCanBeReservedAgainAfterTheGuestCheckedInAndLeft() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(11, 1, 1);
        reserve(seat);
        service.checkIn(seat);
        service.checkOut(seat);
        service.clean(seat);

        Reservation second = service.reserve("m2", seat, 2, single(2));

        assertEquals(second, service.find(seat).orElseThrow());
    }

    @Test
    void cancelStillWorksForASeatReservedWithoutARecord() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(12, 1, 1);
        seat.reserve();
        service.cancel(seat);

        assertTrue(seat.isEmpty());
    }

    @Test
    void restoredRecordsAreVisibleAfterRestart() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(13, 1, 1);
        Reservation made = reserve(seat);

        ReservationBook reloaded = new ReservationBook();
        BookingService restarted = new BookingService(service2(), new CommandManager(), reloaded, CLOCK);
        restarted.restore(service.reservations());

        assertEquals(made, restarted.find(seat).orElseThrow());
    }

    private static PricingService service2() {
        return new PricingService(List.of(new HourlyStrategy(PRICES), new PeriodPassStrategy(PRICES)));
    }

    @Test
    void invalidMemberLeavesTheSeatEmptyAndTheHistoryUntouched() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(14, 1, 1);

        assertThrows(IllegalArgumentException.class, () -> service.reserve(" ", seat, 2, single(2)));

        assertTrue(seat.isEmpty());
        assertFalse(commandManager.canUndo());
        assertTrue(service.reservations().isEmpty());
    }

    @Test
    void aReservationReportsMemberFeeAndPolicyInTheCommandDescription() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(15, 1, 1);
        List<String> lines = new java.util.ArrayList<>();
        commandManager.addListener(new cse.oom.team14.common.command.CommandListener() {
            @Override public void onExecuted(cse.oom.team14.common.command.Command c) { lines.add(c.getDescription()); }
        });

        reserve(seat);

        assertEquals(List.of("1F A-15 — 예약 (m1, 3000원, 시간제)"), lines);
    }

    @Test
    void explicitBookingUsesTheRequestedPeriodAndRejectsPastOrUnavailableSeats() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        Instant start = CLOCK.instant().plusSeconds(3_600);
        TimeRange future = new TimeRange(start, start.plusSeconds(7_200));
        TimeRange past = new TimeRange(CLOCK.instant().minusSeconds(60), start);

        assertThrows(IllegalStateException.class, () -> service.reserve("m1", seat, past, single(2)));
        Reservation reservation = service.reserve("m1", seat, future, single(2));
        assertEquals(future, reservation.period());
        assertThrows(IllegalStateException.class, () -> service.checkIn("m1", seat));
        assertThrows(IllegalStateException.class, () -> service.cancel("m2", seat));
        TimeRange later = new TimeRange(future.end(), future.end().plusSeconds(7_200));
        assertThrows(IllegalStateException.class, () -> service.reserve("m2", seat, later, single(2)));
        service.cancel("m1", seat);
        assertTrue(seat.isEmpty());
        assertNotEquals(reservation.id(), service.reserve("m1", seat, future, single(2)).id());
    }

    @Test
    void memberOwnsTheSameRecordUntilCheckoutAndUndoRestoresIt() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        Reservation reservation = service.reserve("m1", seat, service.periodOf(2), single(2));
        assertThrows(IllegalStateException.class, () -> service.checkIn("m2", seat));
        assertThrows(IllegalStateException.class, () -> service.cancel("m1", seat));
        service.checkIn("m1", seat);
        service.goOut("m1", seat);
        assertSame(reservation, service.find(seat).orElseThrow());
        assertThrows(IllegalStateException.class, () -> service.back("m2", seat));
        service.back("m1", seat);
        assertThrows(IllegalStateException.class, () -> service.checkOut("m2", seat));
        service.checkOut("m1", seat);
        assertTrue(service.find(seat).isEmpty());
        commandManager.undo();
        assertSame(OccupiedState.INSTANCE, seat.getState());
        assertSame(reservation, service.find(seat).orElseThrow());
    }

    @Test
    void expiredReservationRejectsCheckInButCanBeReleasedByAnAdmin() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(3, 1, 1);
        service.reserve("m1", seat, service.periodOf(2), single(2));
        BookingService later = new BookingService(service2(), commandManager, book,
                Clock.offset(CLOCK, Duration.ofHours(2)));

        assertThrows(IllegalStateException.class, () -> later.checkIn("m1", seat));
        assertThrows(IllegalStateException.class, () -> later.cancel("m1", seat));
        assertEquals("예약", seat.getStateName());
        later.cancelAsAdmin(seat);
        assertTrue(seat.isEmpty());
        assertTrue(later.find(seat).isEmpty());
    }

    @Test
    void recoveringAnOccupiedLegacySeatLeavesOtherReservationsIntact() {
        Seat legacy = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        legacy.reserve();
        legacy.checkIn();
        Seat other = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        Reservation otherReservation = reserve(other);

        service.recoverLegacySeat(legacy);

        assertSame(CleaningState.INSTANCE, legacy.getState());
        assertSame(otherReservation, service.find(other).orElseThrow());
        service.clean(legacy);
        assertTrue(legacy.isEmpty());
    }

    @Test
    void recoveringAnAwayLegacySeatCanBeUndoneAndRedone() {
        Seat legacy = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        legacy.reserve();
        legacy.checkIn();
        legacy.goOut();

        service.recoverLegacySeat(legacy);
        assertSame(CleaningState.INSTANCE, legacy.getState());
        commandManager.undo();
        assertSame(AwayState.INSTANCE, legacy.getState());
        commandManager.redo();
        assertSame(CleaningState.INSTANCE, legacy.getState());
        assertTrue(service.find(legacy).isEmpty());
    }

    @Test
    void failedRecoverySaveRestoresTheLegacyAwayState() {
        Seat legacy = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        legacy.reserve();
        legacy.checkIn();
        legacy.goOut();
        CommandManager failingManager = new CommandManager(() -> action -> {
            throw new CommitHook.SaveFailure("저장 실패", new IOException("저장 실패"));
        });
        BookingService failingService = new BookingService(service2(), failingManager, book, CLOCK);

        assertThrows(CommitHook.SaveFailure.class, () -> failingService.recoverLegacySeat(legacy));
        assertSame(AwayState.INSTANCE, legacy.getState());
        assertTrue(failingService.find(legacy).isEmpty());
        assertFalse(failingManager.canUndo());
    }

    @Test
    void recoveryRejectsEmptySeatsAndSeatsWithActiveReservations() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        assertThrows(IllegalStateException.class, () -> service.recoverLegacySeat(seat));
        Reservation reservation = reserve(seat);
        service.checkIn("m1", seat);

        assertThrows(IllegalStateException.class, () -> service.recoverLegacySeat(seat));
        assertSame(OccupiedState.INSTANCE, seat.getState());
        assertSame(reservation, service.find(seat).orElseThrow());
    }

    @Test
    void extensionIsUndoableAndDoesNotReplaceTheReservationIdentity() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(4, 1, 1);
        Reservation reservation = service.reserve("m1", seat, service.periodOf(2), single(2));
        service.checkIn("m1", seat);
        assertThrows(IllegalStateException.class, () -> service.extend("m2", seat, 15));
        service.extend("m1", seat, 15);

        Reservation extended = service.find(seat).orElseThrow();
        assertEquals(reservation.id(), extended.id());
        assertEquals(reservation.period().end().plusSeconds(900), extended.period().end());
        commandManager.undo();
        assertSame(reservation, service.find(seat).orElseThrow());
        commandManager.redo();
        assertSame(extended, service.find(seat).orElseThrow());
    }

    @Test
    void cleaningIdentitySurvivesRedoAndIsConsumedOnReservation() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(5, 1, 1);
        service.reserve("m1", seat, service.periodOf(2), single(2));
        service.checkIn("m1", seat);
        service.checkOut("m1", seat);
        service.clean(seat);
        String readyKey = seat.readyAfterCleanKey();
        assertNotNull(readyKey);
        commandManager.undo();
        assertNull(seat.readyAfterCleanKey());
        commandManager.redo();
        assertEquals(readyKey, seat.readyAfterCleanKey());

        Instant start = CLOCK.instant().plusSeconds(3_600);
        TimeRange future = new TimeRange(start, start.plusSeconds(7_200));
        Reservation next = service.reserve("m2", seat, future, single(2));
        assertNull(seat.readyAfterCleanKey());
        commandManager.undo();
        assertTrue(seat.isEmpty());
        assertEquals(readyKey, seat.readyAfterCleanKey());
        commandManager.redo();
        assertSame(next, service.find(seat).orElseThrow());
        assertNull(seat.readyAfterCleanKey());
        service.cancel("m2", seat);
        assertNull(seat.readyAfterCleanKey());
    }

    @Test
    void reservationRedoCanRestoreTheSameOpenWindowButRejectsItsEnd() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(1, 1, 1);
        Instant start = CLOCK.instant().plusSeconds(3_600);
        TimeRange period = new TimeRange(start, start.plusSeconds(7_200));
        Reservation booked = service.reserve("m1", seat, period, single(2));
        commandManager.undo();
        now.set(start.plusSeconds(60));
        commandManager.redo();
        assertSame(booked, service.find(seat).orElseThrow());
        commandManager.undo();

        now.set(period.end());
        assertThrows(IllegalStateException.class, commandManager::redo);
        assertTrue(seat.isEmpty());
        assertTrue(service.find(seat).isEmpty());
    }

    @Test
    void hourlyReservationRedoAlsoRejectsAnEndedStay() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(15, 1, 1);
        Reservation booked = reserve(seat);
        commandManager.undo();

        now.set(booked.period().end());

        assertThrows(IllegalStateException.class, commandManager::redo);
        assertTrue(seat.isEmpty());
        assertTrue(service.find(seat).isEmpty());
    }

    @Test
    void cancellationRedoRejectsTheReservationStart() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        Instant start = CLOCK.instant().plusSeconds(3_600);
        TimeRange period = new TimeRange(start, start.plusSeconds(7_200));
        Reservation booked = service.reserve("m1", seat, period, single(2));
        service.cancel("m1", seat);
        commandManager.undo();

        now.set(start);
        assertThrows(IllegalStateException.class, commandManager::redo);
        assertEquals("예약", seat.getStateName());
        assertSame(booked, service.find(seat).orElseThrow());
    }

    @Test
    void checkInRedoRejectsTheReservationEnd() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(3, 1, 1);
        TimeRange period = service.periodOf(2);
        Reservation booked = service.reserve("m1", seat, period, single(2));
        service.checkIn("m1", seat);
        commandManager.undo();

        now.set(period.end());
        assertThrows(IllegalStateException.class, commandManager::redo);
        assertEquals("예약", seat.getStateName());
        assertSame(booked, service.find(seat).orElseThrow());
    }

    @Test
    void cancellationUndoCannotRestoreAnEndedReservation() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(2, 1, 1);
        Instant start = CLOCK.instant().plusSeconds(3_600);
        TimeRange period = new TimeRange(start, start.plusSeconds(7_200));
        service.reserve("m1", seat, period, single(2));
        service.cancel("m1", seat);

        now.set(period.end());
        assertThrows(IllegalStateException.class, commandManager::undo);
        assertTrue(seat.isEmpty());
        assertTrue(service.find(seat).isEmpty());
    }

    @Test
    void extensionRedoRejectsTheOriginalReservationEnd() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(4, 1, 1);
        TimeRange period = service.periodOf(2);
        Reservation booked = service.reserve("m1", seat, period, single(2));
        service.checkIn("m1", seat);
        service.extend("m1", seat, 15);
        commandManager.undo();

        now.set(period.end());
        assertThrows(IllegalStateException.class, commandManager::redo);
        assertSame(OccupiedState.INSTANCE, seat.getState());
        assertSame(booked, service.find(seat).orElseThrow());
    }

    @Test
    void extensionUndoRejectsTheOriginalReservationEndWithoutShorteningTheBooking() {
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(4, 1, 1);
        TimeRange period = service.periodOf(2);
        service.reserve("m1", seat, period, single(2));
        service.checkIn("m1", seat);
        service.extend("m1", seat, 15);
        Reservation extended = service.find(seat).orElseThrow();

        now.set(period.end());

        assertThrows(IllegalStateException.class, commandManager::undo);
        assertSame(OccupiedState.INSTANCE, seat.getState());
        assertSame(extended, service.find(seat).orElseThrow());
        assertFalse(commandManager.canRedo());
    }

    @Test
    void failedUndoSaveRestoresExtensionEvenIfTheOriginalWindowClosesDuringSave() {
        TimeRange period = service.periodOf(2);
        CommandManager failingManager = new CommandManager(() -> action -> {
            if (action == CommandAction.UNDO) {
                now.set(period.end());
                throw new CommitHook.SaveFailure("저장 실패", new IOException("저장 실패"));
            }
            return CommitHook.PostCommit.NOOP;
        });
        BookingService failingService = new BookingService(service2(), failingManager, book, time.withZone(CLOCK.getZone()));
        Seat seat = OpenSeatFactory.INSTANCE.createSeat(4, 1, 1);
        failingService.reserve("m1", seat, period, single(2));
        failingService.checkIn("m1", seat);
        failingService.extend("m1", seat, 15);
        Reservation extended = failingService.find(seat).orElseThrow();

        now.set(period.end().minusNanos(1));

        assertThrows(CommitHook.SaveFailure.class, failingManager::undo);
        assertSame(extended, failingService.find(seat).orElseThrow());
        assertTrue(failingManager.canUndo());
        assertFalse(failingManager.canRedo());
    }
}
