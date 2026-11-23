package cse.oom.team14.booking;

import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.pass.PeriodPassBook;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.seat.model.Seat;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import cse.oom.team14.seat.model.SeatFactories;

class ReservationConcurrencyTest {
    @Test
    void onlyOneConcurrentReservationSucceedsForTheSameSeat() throws Exception {
        ZoneId zone = ZoneId.of("Asia/Seoul");
        Clock clock = Clock.fixed(Instant.parse("2026-11-22T01:00:00Z"), zone);
        ReservationBook book = new ReservationBook();
        BookingService service = new BookingService(
                request -> PricingQuote.of("HOURLY", "시간제", 3_000, request),
                new CommandManager(), book, clock, new ReservationPolicy(book, clock),
                new PeriodPassBook(), new ReservationLocks(), new ReservationHistoryBook());
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failure = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = pool.submit(() -> reserve(service, seat, start, success, failure));
            Future<?> second = pool.submit(() -> reserve(service, seat, start, success, failure));
            start.countDown();
            first.get();
            second.get();
        } finally {
            pool.shutdownNow();
        }

        assertEquals(1, success.get());
        assertEquals(1, failure.get());
        assertEquals(1, book.all().size());
        assertEquals("예약", seat.getStateName());
    }

    private static void reserve(BookingService service, Seat seat, CountDownLatch start,
                                AtomicInteger success, AtomicInteger failure) {
        try {
            start.await();
            service.reserve("m1", seat, 2, new TicketSelection.SingleUse(2));
            success.incrementAndGet();
        } catch (Exception ex) {
            failure.incrementAndGet();
        }
    }
}
