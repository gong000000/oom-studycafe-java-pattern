package cse.oom.team14.booking;

import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.NightDiscountDecorator;
import cse.oom.team14.pricing.NightPricingPolicy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.OccupiedState;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {
    private static final PriceList PRICES = StandardPriceList.standard();
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-11-10T10:00:00Z"), ZoneId.of("Asia/Seoul"));

    private final CommandManager commandManager = new CommandManager();
    private final ReservationBook book = new ReservationBook();
    private final BookingService service = new BookingService(new PricingService(List.of(
            new NightDiscountDecorator(new HourlyStrategy(PRICES),
                    new NightPricingPolicy(ZoneId.of("Asia/Seoul"), LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
            new PeriodPassStrategy(PRICES))), commandManager, book, CLOCK);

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
        Seat seat = new Seat(8, 1, 1);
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
        Seat seat = new Seat(9, 1, 1);

        assertThrows(IllegalStateException.class, () -> service.goOut(seat));

        assertEquals(0, commandManager.size());
    }

    @Test
    void reservePricesTheTicketAndMovesTheSeatToReserved() {
        Seat seat = new Seat(3, 1, 1);

        Reservation reservation = reserve(seat);

        assertEquals(3_000, reservation.seatFeeWon());
        assertEquals("시간제", reservation.policyName());
        assertEquals("HOURLY", reservation.charge().strategyId());
        assertEquals("예약", seat.getStateName());
    }

    @Test
    void reserveKeepsTheSeatEmptyWhenThePricingRejectsTheRequest() {
        Seat seat = new Seat(4, 1, 1);

        assertThrows(RuntimeException.class, () -> service.reserve("m1", seat, 3, single(2)));

        assertTrue(seat.isEmpty());
        assertTrue(book.all().isEmpty());
    }

    @Test
    void reserveFailsWhenTheSeatIsAlreadyReserved() {
        Seat seat = new Seat(5, 1, 1);
        reserve(seat);

        assertThrows(IllegalStateException.class, () -> service.reserve("m2", seat, 2, single(2)));

        assertEquals("m1", service.find(seat).orElseThrow().memberId());
        assertEquals(1, commandManager.size());
    }

    @Test
    void cancelReleasesTheSeatAndDropsTheReservation() {
        Seat seat = new Seat(6, 1, 1);
        reserve(seat);

        service.cancel(seat);

        assertTrue(seat.isEmpty());
        assertTrue(service.find(seat).isEmpty());
    }

    @Test
    void findsTheReservationOfAReservedSeat() {
        Seat seat = new Seat(8, 1, 1);
        reserve(seat);

        assertEquals("1F/A/8", service.find(seat).orElseThrow().seatKey());
    }

    @Test
    void undoOfAReservationAlsoRemovesTheRecord() {
        Seat seat = new Seat(7, 1, 1);
        reserve(seat);

        commandManager.undo();

        assertTrue(seat.isEmpty());
        assertTrue(service.reservations().isEmpty());
    }

    @Test
    void redoOfAReservationRestoresSeatAndRecordTogether() {
        Seat seat = new Seat(7, 1, 1);
        Reservation made = reserve(seat);
        commandManager.undo();

        commandManager.redo();

        assertEquals("예약", seat.getStateName());
        assertEquals(made, service.find(seat).orElseThrow());
    }

    @Test
    void undoOfACancellationBringsTheRecordBack() {
        Seat seat = new Seat(9, 1, 1);
        Reservation made = reserve(seat);
        service.cancel(seat);

        commandManager.undo();

        assertEquals("예약", seat.getStateName());
        assertEquals(made, service.find(seat).orElseThrow());
    }

    @Test
    void resetSeatsClearsRecordsAndUndoRestoresThem() {
        Seat a = new Seat(1, 1, 1);
        Seat b = new Seat(2, 1, 1);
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
    void checkInConsumesTheReservationRecordAndUndoRestoresIt() {
        Seat seat = new Seat(10, 1, 1);
        Reservation made = reserve(seat);

        service.checkIn(seat);

        assertSame(OccupiedState.INSTANCE, seat.getState());
        assertTrue(service.find(seat).isEmpty());

        commandManager.undo();

        assertEquals("예약", seat.getStateName());
        assertEquals(made, service.find(seat).orElseThrow());
    }

    @Test
    void aSeatCanBeReservedAgainAfterTheGuestCheckedInAndLeft() {
        Seat seat = new Seat(11, 1, 1);
        reserve(seat);
        service.checkIn(seat);
        seat.checkOut();
        seat.clean();

        Reservation second = service.reserve("m2", seat, 2, single(2));

        assertEquals(second, service.find(seat).orElseThrow());
    }

    @Test
    void cancelStillWorksForASeatReservedWithoutARecord() {
        Seat seat = new Seat(12, 1, 1);
        seat.reserve();
        service.cancel(seat);

        assertTrue(seat.isEmpty());
    }

    @Test
    void restoredRecordsAreVisibleAfterRestart() {
        Seat seat = new Seat(13, 1, 1);
        Reservation made = reserve(seat);

        ReservationBook reloaded = new ReservationBook();
        BookingService restarted = new BookingService(service2(), new CommandManager(), reloaded, CLOCK);
        restarted.restore(service.reservations());

        assertEquals(made, restarted.find(seat).orElseThrow());
    }

    private static PricingService service2() {
        return new PricingService(List.of(new HourlyStrategy(PRICES)));
    }

    @Test
    void invalidMemberLeavesTheSeatEmptyAndTheHistoryUntouched() {
        Seat seat = new Seat(14, 1, 1);

        assertThrows(IllegalArgumentException.class, () -> service.reserve(" ", seat, 2, single(2)));

        assertTrue(seat.isEmpty());
        assertFalse(commandManager.canUndo());
        assertTrue(service.reservations().isEmpty());
    }

    @Test
    void aReservationReportsMemberFeeAndPolicyInTheCommandDescription() {
        Seat seat = new Seat(15, 1, 1);
        List<String> lines = new java.util.ArrayList<>();
        commandManager.addListener(new cse.oom.team14.booking.command.CommandListener() {
            @Override public void onExecuted(cse.oom.team14.booking.command.Command c) { lines.add(c.getDescription()); }
        });

        reserve(seat);

        assertEquals(List.of("1F A-15 — 예약 (m1, 3000원, 시간제)"), lines);
    }
}
