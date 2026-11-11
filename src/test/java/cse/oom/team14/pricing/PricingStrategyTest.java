package cse.oom.team14.pricing;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.ASSIGNED_SEAT_MISMATCH;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.PERIOD_PASS_NOT_VALID;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.TICKET_DURATION_EXCEEDED;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PricingStrategyTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String SEAT_KEY = "1F/A/1";

    private final PricingService service = new PricingService(List.of(
            new NightDiscountStrategy(nightPolicy(20)),
            new HourlyStrategy(),
            new PeriodPassStrategy()));

    private static NightPricingPolicy nightPolicy(int discountPercent) {
        return new NightPricingPolicy(SEOUL, LocalTime.of(22, 0), LocalTime.of(6, 0), discountPercent);
    }

    private static TimeRange range(String start, String end) {
        return new TimeRange(LocalDateTime.parse(start).atZone(SEOUL).toInstant(),
                LocalDateTime.parse(end).atZone(SEOUL).toInstant());
    }

    @Test
    void chargesThePostedPriceOutsideTheNightWindow() {
        var quote = service.quote(new PricingRequest(range("2026-11-10T10:00", "2026-11-10T12:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("시간제", quote.strategyId());
        assertEquals(3_000, quote.seatFeeWon());
    }

    @Test
    void discountsAReservationFullyInsideTheNightWindow() {
        var quote = service.quote(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("심야할인", quote.strategyId());
        assertEquals(2_400, quote.seatFeeWon());
    }

    @Test
    void appliesTheDiscountPercentOfTheGivenPolicy() {
        var tenPercent = new PricingService(List.of(
                new NightDiscountStrategy(nightPolicy(10)),
                new HourlyStrategy()));
        var quote = tenPercent.quote(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(4)));

        assertEquals("심야할인", quote.strategyId());
        assertEquals(4_500, quote.seatFeeWon());
    }

    @Test
    void rejectsAReservationLongerThanThePurchasedTicket() {
        var request = new PricingRequest(range("2026-11-10T10:00", "2026-11-10T12:01"),
                SEAT_KEY, new TicketSelection.SingleUse(2));

        var rejection = assertThrows(PricingRejectedException.class, () -> service.quote(request));

        assertEquals(TICKET_DURATION_EXCEEDED, rejection.reason());
    }

    @Test
    void chargesThePeriodPassPriceWhenThePassCoversTheReservation() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4, reservation, Optional.empty());

        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));

        assertEquals("정액권", quote.strategyId());
        assertEquals(120_000, quote.seatFeeWon());
    }

    @Test
    void rejectsAPeriodPassThatDoesNotCoverTheWholeReservation() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4,
                range("2026-11-10T11:00", "2026-11-11T11:00"), Optional.empty());

        var rejection = assertThrows(PricingRejectedException.class,
                () -> service.quote(new PricingRequest(reservation, SEAT_KEY, pass)));

        assertEquals(PERIOD_PASS_NOT_VALID, rejection.reason());
    }

    @Test
    void rejectsAPeriodPassBoundToAnotherSeat() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4, reservation, Optional.of("1F/A/2"));

        var rejection = assertThrows(PricingRejectedException.class,
                () -> service.quote(new PricingRequest(reservation, SEAT_KEY, pass)));

        assertEquals(ASSIGNED_SEAT_MISMATCH, rejection.reason());
    }

    @Test
    void rejectsATicketThatNoRegisteredStrategySupports() {
        var hourlyOnly = new PricingService(List.of(new HourlyStrategy()));
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4, reservation, Optional.empty());

        var rejection = assertThrows(PricingRejectedException.class,
                () -> hourlyOnly.quote(new PricingRequest(reservation, SEAT_KEY, pass)));

        assertEquals(UNSUPPORTED_TICKET, rejection.reason());
    }

    @Test
    void rejectsEmptyOrReversedTimeRanges() {
        assertThrows(IllegalArgumentException.class, () -> range("2026-11-10T10:00", "2026-11-10T10:00"));
        assertThrows(IllegalArgumentException.class, () -> range("2026-11-10T10:00", "2026-11-10T09:00"));
    }
}
