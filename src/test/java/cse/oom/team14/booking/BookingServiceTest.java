package cse.oom.team14.booking;

import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.core.persistence.CommitPhase;
import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.NightDiscountPolicy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingRejectedException;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.DiscountDecorator;
import cse.oom.team14.pass.PeriodPassBook;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.OccupiedState;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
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
import cse.oom.team14.seat.model.SeatFactories;

class BookingServiceTest {
    private static final PriceList PRICES = StandardPriceList.standard();
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-11-10T10:00:00Z"), ZoneId.of("Asia/Seoul"));

    private final CommandManager commandManager = new CommandManager();
    private final ReservationBook book = new ReservationBook();
    private final AtomicReference<Instant> now = new AtomicReference<>(CLOCK.instant());
    private final InstantSource time = now::get;
    private final BookingService service = new BookingService(new PricingService(List.of(
            new DiscountDecorator(new HourlyStrategy(PRICES),
                    new NightDiscountPolicy(ZoneId.of("Asia/Seoul"), LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
            new PeriodPassStrategy(PRICES))), commandManager, book, time.withZone(CLOCK.getZone()),
            new ReservationPolicy(book, time.withZone(CLOCK.getZone())),
            new PeriodPassBook(), new ReservationLocks(), new ReservationHistoryBook());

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
    void hoursReservationStartsAtTheCurrentMinute() {
        now.set(Instant.parse("2026-11-10T10:37:45Z"));
        Seat seat = SeatFactories.open().createSeat(9, 1, 1);

        Reservation reservation = service.reserve("m1", seat, 2, single(2));

        assertEquals("2026-11-10T10:37:00Z", reservation.period().start().toString());
        assertEquals("2026-11-10T12:37:00Z", reservation.period().end().toString());
    }

    @Test
    void rejectsNullSeatBeforeReservation() {
        assertThrows(IllegalArgumentException.class, () -> service.reserve("m1", null, 2, single(2)));
    }

    @Test
    void passRedemptionCannotBeSelectedWithoutAnOwnedPass() {
        Seat seat = SeatFactories.open().createSeat(9, 1, 1);

        assertThrows(IllegalArgumentException.class,
                () -> service.reserve("m1", seat, service.periodOf(2), new TicketSelection.PassRedemption()));
        assertThrows(IllegalArgumentException.class,
                () -> service.quote("m1", seat, service.periodOf(2), new TicketSelection.PassRedemption()));
        assertTrue(seat.isEmpty());
        assertTrue(book.all().isEmpty());
    }

    @Test
    void everySeatActionGoesThroughTheServiceAndIsUndoable() {
        Seat seat = SeatFactories.open().createSeat(8, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(9, 1, 1);

        assertThrows(IllegalStateException.class, () -> service.goOut(seat));

        assertEquals(0, commandManager.size());
    }

    @Test
    void reservePricesTheTicketAndMovesTheSeatToReserved() {
        Seat seat = SeatFactories.open().createSeat(3, 1, 1);

        Reservation reservation = reserve(seat);

        assertEquals(3_000, reservation.seatFeeWon());
        assertEquals("시간제", reservation.policyName());
        assertEquals("HOURLY", reservation.charge().strategyId());
        assertEquals("예약", seat.getStateName());
    }

    @Test
    void reserveKeepsTheSeatEmptyWhenThePricingRejectsTheRequest() {
        Seat seat = SeatFactories.open().createSeat(4, 1, 1);

        assertThrows(PricingRejectedException.class, () -> service.reserve("m1", seat, 3, single(2)));

        assertTrue(seat.isEmpty());
        assertTrue(book.all().isEmpty());
    }

    @Test
    void reserveFailsWhenTheSeatIsAlreadyReserved() {
        Seat seat = SeatFactories.open().createSeat(5, 1, 1);
        reserve(seat);

        assertThrows(IllegalStateException.class, () -> service.reserve("m2", seat, 2, single(2)));

        assertEquals("m1", service.find(seat).orElseThrow().memberId());
        assertEquals(1, commandManager.size());
    }

    @Test
    void cancelReleasesTheSeatAndDropsTheReservation() {
        Seat seat = SeatFactories.open().createSeat(6, 1, 1);
        reserve(seat);

        service.cancel(seat);

        assertTrue(seat.isEmpty());
        assertTrue(service.find(seat).isEmpty());
    }

    @Test
    void findsTheReservationOfAReservedSeat() {
        Seat seat = SeatFactories.open().createSeat(8, 1, 1);
        reserve(seat);

        assertEquals("1F/A/8", service.find(seat).orElseThrow().seatKey());
    }

    @Test
    void undoOfAReservationAlsoRemovesTheRecord() {
        Seat seat = SeatFactories.open().createSeat(7, 1, 1);
        reserve(seat);

        commandManager.undo();

        assertTrue(seat.isEmpty());
        assertTrue(service.reservations().isEmpty());
    }

    @Test
    void redoOfAReservationRestoresSeatAndRecordTogether() {
        Seat seat = SeatFactories.open().createSeat(7, 1, 1);
        Reservation made = reserve(seat);
        commandManager.undo();

        commandManager.redo();

        assertEquals("예약", seat.getStateName());
        assertEquals(made, service.find(seat).orElseThrow());
    }

    @Test
    void undoOfACancellationBringsTheRecordBack() {
        Seat seat = SeatFactories.open().createSeat(9, 1, 1);
        Reservation made = reserve(seat);
        service.cancel(seat);

        commandManager.undo();

        assertEquals("예약", seat.getStateName());
        assertEquals(made, service.find(seat).orElseThrow());
    }

    @Test
    void resetSeatsClearsRecordsAndUndoRestoresThem() {
        Seat a = SeatFactories.open().createSeat(1, 1, 1);
        Seat b = SeatFactories.open().createSeat(2, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(10, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(11, 1, 1);
        reserve(seat);
        service.checkIn(seat);
        service.checkOut(seat);
        service.clean(seat);

        Reservation second = service.reserve("m2", seat, 2, single(2));

        assertEquals(second, service.find(seat).orElseThrow());
    }

    @Test
    void cancelStillWorksForASeatReservedWithoutARecord() {
        Seat seat = SeatFactories.open().createSeat(12, 1, 1);
        seat.reserve();
        service.cancel(seat);

        assertTrue(seat.isEmpty());
    }

    @Test
    void restoredRecordsAreVisibleAfterRestart() {
        Seat seat = SeatFactories.open().createSeat(13, 1, 1);
        Reservation made = reserve(seat);

        ReservationBook reloaded = new ReservationBook();
        reloaded.putAll(service.reservations());
        BookingService restarted = new BookingService(service2(), new CommandManager(), reloaded, CLOCK,
                new ReservationPolicy(reloaded, CLOCK), new PeriodPassBook(), new ReservationLocks(),
                new ReservationHistoryBook());

        assertEquals(made, restarted.find(seat).orElseThrow());
    }

    private static PricingService service2() {
        return new PricingService(List.of(new HourlyStrategy(PRICES), new PeriodPassStrategy(PRICES)));
    }

    @Test
    void invalidMemberLeavesTheSeatEmptyAndTheHistoryUntouched() {
        Seat seat = SeatFactories.open().createSeat(14, 1, 1);

        assertThrows(IllegalArgumentException.class, () -> service.reserve(" ", seat, 2, single(2)));

        assertTrue(seat.isEmpty());
        assertFalse(commandManager.canUndo());
        assertTrue(service.reservations().isEmpty());
    }

    @Test
    void aReservationReportsMemberFeeAndPolicyInTheCommandDescription() {
        Seat seat = SeatFactories.open().createSeat(15, 1, 1);
        List<String> lines = new java.util.ArrayList<>();
        commandManager.addListener(new cse.oom.team14.core.command.CommandListener() {
            @Override public void onExecuted(cse.oom.team14.core.command.Command c) { lines.add(c.getDescription()); }
        });

        reserve(seat);

        assertEquals(List.of("1F A-15 — 예약 (m1, 3000원, 시간제)"), lines);
    }

    @Test
    void explicitBookingUsesTheRequestedPeriodAndRejectsPastOrUnavailableSeats() {
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(2, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(3, 1, 1);
        service.reserve("m1", seat, service.periodOf(2), single(2));
        BookingService later = new BookingService(service2(), commandManager, book,
                Clock.offset(CLOCK, Duration.ofHours(2)),
                new ReservationPolicy(book, Clock.offset(CLOCK, Duration.ofHours(2))),
                new PeriodPassBook(), new ReservationLocks(), new ReservationHistoryBook());

        assertThrows(IllegalStateException.class, () -> later.checkIn("m1", seat));
        assertThrows(IllegalStateException.class, () -> later.cancel("m1", seat));
        assertEquals("예약", seat.getStateName());
        later.cancelAsAdmin(seat);
        assertTrue(seat.isEmpty());
        assertTrue(later.find(seat).isEmpty());
    }

    @Test
    void extensionIsUndoableAndDoesNotReplaceTheReservationIdentity() {
        Seat seat = SeatFactories.open().createSeat(4, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(5, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(15, 1, 1);
        Reservation booked = reserve(seat);
        commandManager.undo();

        now.set(booked.period().end());

        assertThrows(IllegalStateException.class, commandManager::redo);
        assertTrue(seat.isEmpty());
        assertTrue(service.find(seat).isEmpty());
    }

    @Test
    void cancellationRedoRejectsTheReservationStart() {
        Seat seat = SeatFactories.open().createSeat(2, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(3, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(2, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(4, 1, 1);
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
        Seat seat = SeatFactories.open().createSeat(4, 1, 1);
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
        CommandManager failingManager = CommandManager.withCommit(() -> action -> {
            if (action == CommitPhase.UNDO) {
                now.set(period.end());
                throw new CommitHook.SaveFailure("저장 실패", new IOException("저장 실패"));
            }
            return CommitHook.PostCommit.NOOP;
        });
        BookingService failingService = new BookingService(service2(), failingManager, book, time.withZone(CLOCK.getZone()),
                new ReservationPolicy(book, time.withZone(CLOCK.getZone())),
            new PeriodPassBook(), new ReservationLocks(), new ReservationHistoryBook());
        Seat seat = SeatFactories.open().createSeat(4, 1, 1);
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

    @Test
    void meetingRoomRequiresAtLeastTwoHours() {
        Seat meeting = SeatFactories.meetingRoom().createSeat(1, 3, 1);

        assertThrows(IllegalArgumentException.class, () -> service.reserve("m1", meeting, 1, single(1)));

        assertTrue(meeting.isEmpty());
        assertTrue(book.all().isEmpty());
    }

    @Test
    void phoneBoothCapsReservationsAtTwoHours() {
        Seat booth = SeatFactories.phoneBooth().createSeat(1, 3, 3);

        assertThrows(IllegalArgumentException.class, () -> service.reserve("m1", booth, 3, single(3)));

        assertTrue(booth.isEmpty());
        assertTrue(book.all().isEmpty());
    }

    @Test
    void loungeSeatAllowsTwoToFourHours() {
        Seat lounge = SeatFactories.lounge().createSeat(1, 2, 3);

        assertThrows(IllegalArgumentException.class, () -> service.reserve("m1", lounge, 1, single(1)));
        assertThrows(IllegalArgumentException.class, () -> service.reserve("m1", lounge, 6, single(6)));
        service.reserve("m1", lounge, 4, single(4));

        assertEquals("예약", lounge.getStateName());
    }

    @Test
    void extensionCannotExceedTheSeatTimeLimit() {
        Seat lounge = SeatFactories.lounge().createSeat(1, 2, 3);
        service.reserve("m1", lounge, 4, single(4));
        service.checkIn("m1", lounge);

        assertThrows(IllegalArgumentException.class, () -> service.extend("m1", lounge, 30));

        assertEquals(4 * 60, ChronoUnit.MINUTES.between(
                service.find(lounge).orElseThrow().period().start(),
                service.find(lounge).orElseThrow().period().end()));
    }
}
