package cse.oom.team14.booking;

import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.pass.PeriodPassBook;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.reservation.model.ReservationAction;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.seat.model.OpenSeatFactory;
import cse.oom.team14.seat.model.Seat;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReservationHistoryFlowTest {
    @Test
    void serviceRecordsReserveCancelExtendAndCheckOutHistory() {
        ZoneId zone = ZoneId.of("Asia/Seoul");
        Clock clock = Clock.fixed(Instant.parse("2026-11-22T01:00:00Z"), zone);
        ReservationBook book = new ReservationBook();
        ReservationHistoryBook history = new ReservationHistoryBook();
        BookingService service = new BookingService(
                request -> PricingQuote.of("HOURLY", "시간제", 3_000, request),
                new CommandManager(), book, clock, new ReservationPolicy(book, clock),
                new PeriodPassBook(), new ReservationLocks(), history);

        Seat second = new OpenSeatFactory().createSeat(2, 1, 1);
        service.reserve("m1", second, 2, new TicketSelection.SingleUse(2));
        service.checkIn("m1", second);
        service.extend("m1", second, 30);

        Seat third = new OpenSeatFactory().createSeat(3, 1, 1);
        service.reserve("m1", third, 2, new TicketSelection.SingleUse(2));
        service.checkIn("m1", third);
        service.checkOut("m1", third);

        Set<ReservationAction> actions = history.all().stream()
                .map(entry -> entry.action())
                .collect(Collectors.toSet());
        assertEquals(Set.of(ReservationAction.RESERVED, ReservationAction.EXTENDED,
                ReservationAction.CHECKED_OUT), actions);
        assertEquals(4, history.all().size());
    }
}
