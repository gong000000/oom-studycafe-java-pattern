package cse.oom.team14.pricing;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.INSUFFICIENT_TIME_CREDIT;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.OUTSIDE_RESERVED_TIME;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.TICKET_DURATION_EXCEEDED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PricingUseTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String SEAT_KEY = "1F/A/1";
    private final PricingService service = new PricingService(NightPricingPolicy.demonstration());

    @Test
    void acceptsActualUseExactlyAtTheReservationAndTicketLimits() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals(0, service.validateUse(quote, reservation, OptionalLong.empty()));
    }

    @Test
    void preservesThePrepaidFeeAfterShorterUseAndAPolicyChange() {
        var reservation = range("2026-11-10T22:00", "2026-11-11T00:00");
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, new TicketSelection.SingleUse(2)));
        var actual = range("2026-11-10T23:00", "2026-11-10T23:45");
        var updatedPolicy = new NightPricingPolicy(SEOUL, LocalTime.of(22, 0), LocalTime.of(6, 0), 0);

        assertEquals(0, new PricingService(updatedPolicy).validateUse(quote, actual, OptionalLong.empty()));
        assertEquals(2_400, quote.seatFeeWon());
    }

    @ParameterizedTest
    @CsvSource({
        "2026-11-10T09:59:59, 2026-11-10T11:00",
        "2026-11-10T11:00, 2026-11-10T12:00:01"
    })
    void rejectsActualUseOutsideTheQuotedReservationEvenWithTicketTimeLeft(String start, String end) {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, new TicketSelection.SingleUse(4)));
        var actual = range(start, end);

        var rejection = assertThrows(PricingRejectedException.class,
                () -> service.validateUse(quote, actual, OptionalLong.empty()));

        assertEquals(OUTSIDE_RESERVED_TIME, rejection.reason());
        assertEquals(5_000, quote.seatFeeWon());
    }

    @Test
    void identifiesActualUseBeyondThePurchasedTicketDuration() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, new TicketSelection.SingleUse(2)));
        var actual = range("2026-11-10T10:00", "2026-11-10T12:00:01");

        var rejection = assertThrows(PricingRejectedException.class,
                () -> service.validateUse(quote, actual, OptionalLong.empty()));

        assertEquals(TICKET_DURATION_EXCEEDED, rejection.reason());
    }

    @Test
    void doesNotDebitTimeCreditWhenUsingASelectedPeriodPass() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", reservation, Optional.empty());
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));
        var actual = range("2026-11-10T10:00", "2026-11-10T11:30");

        assertEquals(0, service.validateUse(quote, actual, OptionalLong.empty()));
    }

    @ParameterizedTest
    @CsvSource({
        "2026-11-10T11:10:00, 70",
        "2026-11-10T11:10:01, 71"
    })
    void roundsOnlyTheActualElapsedTimeForTimeCredit(String actualEnd, long expectedMinutes) {
        var reservation = range("2026-11-10T10:00", "2026-11-10T11:30");
        var pass = new TicketSelection.TimeCredit("credit-1", 90);
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));
        var actual = range("2026-11-10T10:00", actualEnd);

        assertEquals(expectedMinutes, service.validateUse(quote, actual, OptionalLong.of(expectedMinutes)));
        assertEquals(expectedMinutes, service.validateUse(quote, actual, OptionalLong.of(expectedMinutes)));
        assertEquals(90, pass.remainingMinutes());
    }

    @Test
    void rejectsAnInsufficientCurrentTimeCreditBalance() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T11:30");
        var pass = new TicketSelection.TimeCredit("credit-1", 90);
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));
        var actual = range("2026-11-10T10:00", "2026-11-10T11:10:01");

        var rejection = assertThrows(PricingRejectedException.class,
                () -> service.validateUse(quote, actual, OptionalLong.of(70)));

        assertEquals(INSUFFICIENT_TIME_CREDIT, rejection.reason());
    }

    @Test
    void requiresTheCurrentBalanceForTimeCreditCheckout() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T11:30");
        var pass = new TicketSelection.TimeCredit("credit-1", 90);
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));

        assertThrows(IllegalArgumentException.class,
                () -> service.validateUse(quote, reservation, OptionalLong.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> service.validateUse(quote, reservation, OptionalLong.of(-1)));
    }

    private static TimeRange range(String start, String end) {
        return new TimeRange(LocalDateTime.parse(start).atZone(SEOUL).toInstant(),
                LocalDateTime.parse(end).atZone(SEOUL).toInstant());
    }
}
