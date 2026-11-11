package cse.oom.team14.booking;

import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.NightDiscountStrategy;
import cse.oom.team14.pricing.NightPricingPolicy;
import cse.oom.team14.pricing.PeriodPassStrategy;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.ReservedState;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {
    private final CommandManager commandManager = new CommandManager();
    private final BookingService service = new BookingService(new PricingService(List.of(
            new NightDiscountStrategy(new NightPricingPolicy(ZoneId.of("Asia/Seoul"),
                    LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
            new HourlyStrategy(),
            new PeriodPassStrategy())), commandManager);

    private static TimeRange hours(int count) {
        Instant start = Instant.parse("2026-11-10T10:00:00Z");
        return new TimeRange(start, start.plus(count, ChronoUnit.HOURS));
    }

    @Test
    void reservePricesTheTicketAndMovesTheSeatToReserved() {
        Seat seat = new Seat(3, 1, 1);

        Reservation reservation = service.reserve("m1", seat, hours(2), new TicketSelection.SingleUse(2));

        assertEquals(3_000, reservation.seatFeeWon());
        assertEquals("시간제", reservation.pricingPolicy());
        assertTrue(seat.getState() instanceof ReservedState);
    }

    @Test
    void reserveKeepsTheSeatEmptyWhenThePricingRejectsTheRequest() {
        Seat seat = new Seat(4, 1, 1);

        assertThrows(RuntimeException.class,
                () -> service.reserve("m1", seat, hours(3), new TicketSelection.SingleUse(2)));

        assertTrue(seat.getState() instanceof EmptyState);
    }

    @Test
    void reserveFailsWhenTheSeatIsAlreadyReserved() {
        Seat seat = new Seat(5, 1, 1);
        service.reserve("m1", seat, hours(2), new TicketSelection.SingleUse(2));

        assertThrows(IllegalStateException.class,
                () -> service.reserve("m2", seat, hours(2), new TicketSelection.SingleUse(2)));
    }

    @Test
    void cancelReleasesTheSeatAndDropsTheReservation() {
        Seat seat = new Seat(6, 1, 1);
        service.reserve("m1", seat, hours(2), new TicketSelection.SingleUse(2));

        service.cancel(seat);

        assertTrue(seat.getState() instanceof EmptyState);
        assertTrue(service.find(seat).isEmpty());
    }

    @Test
    void undoRestoresTheSeatAfterAReservation() {
        Seat seat = new Seat(7, 1, 1);
        service.reserve("m1", seat, hours(2), new TicketSelection.SingleUse(2));

        commandManager.undo();

        assertTrue(seat.getState() instanceof EmptyState);
    }

    @Test
    void findsTheReservationOfAReservedSeat() {
        Seat seat = new Seat(8, 1, 1);
        service.reserve("m1", seat, hours(2), new TicketSelection.SingleUse(2));

        assertEquals("1F/A/8", service.find(seat).orElseThrow().seatKey());
    }
}
