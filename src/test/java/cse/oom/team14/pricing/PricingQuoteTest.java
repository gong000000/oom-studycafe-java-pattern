package cse.oom.team14.pricing;

import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static cse.oom.team14.pricing.PricingQuote.Strategy.FLAT_RATE;
import static cse.oom.team14.pricing.PricingQuote.Strategy.HOURLY;
import static cse.oom.team14.pricing.PricingQuote.Strategy.NIGHT_DISCOUNT;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.INSUFFICIENT_TIME_CREDIT;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.PERIOD_PASS_NOT_VALID;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.ASSIGNED_SEAT_MISMATCH;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.TICKET_DURATION_EXCEEDED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingQuoteTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String SEAT_KEY = "1F/A/1";
    private final PricingService service = new PricingService(NightPricingPolicy.demonstration());

    @Test
    void exposesOnlyQuotesCreatedInsideThePricingPackage() {
        assertEquals(0, PricingQuote.class.getConstructors().length);
        assertTrue(PricingQuote.class.isSealed());
        for (Class<?> implementation : PricingQuote.class.getPermittedSubclasses()) {
            assertFalse(Modifier.isPublic(implementation.getModifiers()));
        }
    }

    @Test
    void pricesTheSelectedFourHourTicketForATwoHourReservation() {
        var request = new PricingRequest(range("2026-11-10T10:00", "2026-11-10T12:00"),
                SEAT_KEY, new TicketSelection.SingleUse(4));

        var quote = service.quote(request);

        assertEquals(HOURLY, quote.strategy());
        assertEquals(5_000, quote.seatFeeWon());
        assertEquals(request, quote.request());
    }

    @ParameterizedTest
    @CsvSource({
        "2026-11-10T22:00, 2026-11-11T00:00",
        "2026-11-10T23:00, 2026-11-11T01:00",
        "2026-11-11T04:00, 2026-11-11T06:00"
    })
    void discountsAReservationFullyInsideOneNightWindow(String start, String end) {
        var quote = service.quote(new PricingRequest(range(start, end), SEAT_KEY,
                new TicketSelection.SingleUse(2)));

        assertEquals(NIGHT_DISCOUNT, quote.strategy());
        assertEquals(2_400, quote.seatFeeWon());
    }

    @ParameterizedTest
    @CsvSource({
        "2026-11-10T21:30, 2026-11-10T23:30",
        "2026-11-11T05:00, 2026-11-11T07:00",
        "2026-11-11T06:00, 2026-11-11T08:00"
    })
    void chargesThePostedPriceOutsideTheFullNightWindow(String start, String end) {
        var quote = service.quote(new PricingRequest(range(start, end), SEAT_KEY,
                new TicketSelection.SingleUse(2)));

        assertEquals(HOURLY, quote.strategy());
        assertEquals(3_000, quote.seatFeeWon());
    }

    @Test
    void discountsTheSelectedTicketPriceUsingTheSuppliedPolicy() {
        var customPolicy = new NightPricingPolicy(SEOUL, LocalTime.of(21, 0), LocalTime.of(23, 0), 10);
        var request = new PricingRequest(range("2026-11-10T21:00", "2026-11-10T23:00"),
                SEAT_KEY, new TicketSelection.SingleUse(4));

        var quote = new PricingService(customPolicy).quote(request);

        assertEquals(NIGHT_DISCOUNT, quote.strategy());
        assertEquals(4_500, quote.seatFeeWon());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 101})
    void rejectsDiscountPercentOutsideTheAllowedRange(int discountPercent) {
        assertThrows(IllegalArgumentException.class,
                () -> new NightPricingPolicy(SEOUL, LocalTime.of(22, 0), LocalTime.of(6, 0), discountPercent));
    }

    @ParameterizedTest
    @CsvSource({"0, 3000", "100, 0"})
    void acceptsDiscountPercentAtBothBounds(int discountPercent, long expectedFee) {
        var policy = new NightPricingPolicy(SEOUL, LocalTime.of(22, 0), LocalTime.of(6, 0), discountPercent);
        var request = new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2));

        assertEquals(expectedFee, new PricingService(policy).quote(request).seatFeeWon());
    }

    @ParameterizedTest
    @CsvSource({
        "2026-11-10T10:00, 2026-11-10T12:00:01",
        "2026-11-10T22:00, 2026-11-11T00:00:01"
    })
    void rejectsAReservationOneSecondPastTheSelectedTicketLimit(String start, String end) {
        var request = new PricingRequest(range(start, end), SEAT_KEY, new TicketSelection.SingleUse(2));

        var rejection = assertThrows(PricingRejectedException.class, () -> service.quote(request));

        assertEquals(TICKET_DURATION_EXCEEDED, rejection.reason());
    }

    @Test
    void honorsASelectedPeriodPassDuringNightHours() {
        var reservation = range("2026-11-10T22:00", "2026-11-11T00:00");
        var pass = new TicketSelection.PeriodPass("period-1", reservation, Optional.of(SEAT_KEY));
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));

        assertEquals(FLAT_RATE, quote.strategy());
        assertEquals(0, quote.seatFeeWon());
        assertEquals(pass, quote.request().selection());
    }

    @ParameterizedTest
    @CsvSource({
        "2026-11-10T21:00, 2026-11-10T21:59:59",
        "2026-11-10T22:00, 2026-11-10T23:59:59",
        "2026-11-10T22:00:01, 2026-11-11T00:00"
    })
    void rejectsASelectedPeriodPassThatDoesNotCoverTheFullReservation(String validStart, String validEnd) {
        var reservation = range("2026-11-10T22:00", "2026-11-11T00:00");
        var pass = new TicketSelection.PeriodPass("period-1", range(validStart, validEnd), Optional.empty());
        var request = new PricingRequest(reservation, SEAT_KEY, pass);

        var rejection = assertThrows(PricingRejectedException.class, () -> service.quote(request));

        assertEquals(PERIOD_PASS_NOT_VALID, rejection.reason());
    }

    @Test
    void rejectsASelectedPeriodPassForADifferentAssignedSeat() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", reservation, Optional.of("1F/A/2"));
        var request = new PricingRequest(reservation, SEAT_KEY, pass);

        var rejection = assertThrows(PricingRejectedException.class, () -> service.quote(request));

        assertEquals(ASSIGNED_SEAT_MISMATCH, rejection.reason());
    }

    @Test
    void honorsTheSelectedTimeCreditWhenTheBalanceExactlyCoversTheReservation() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T11:30");
        var pass = new TicketSelection.TimeCredit("credit-1", 90);

        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));

        assertEquals(FLAT_RATE, quote.strategy());
        assertEquals(0, quote.seatFeeWon());
    }

    @Test
    void rejectsTheSelectedTimeCreditWhenItsBalanceIsOneMinuteShort() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T11:30");
        var request = new PricingRequest(reservation, SEAT_KEY, new TicketSelection.TimeCredit("credit-1", 89));

        var rejection = assertThrows(PricingRejectedException.class, () -> service.quote(request));

        assertEquals(INSUFFICIENT_TIME_CREDIT, rejection.reason());
    }

    @Test
    void rejectsEmptyOrReversedTimeRanges() {
        assertThrows(IllegalArgumentException.class, () -> range("2026-11-10T10:00", "2026-11-10T10:00"));
        assertThrows(IllegalArgumentException.class, () -> range("2026-11-10T10:00", "2026-11-10T09:00"));
    }

    private static TimeRange range(String start, String end) {
        return new TimeRange(LocalDateTime.parse(start).atZone(SEOUL).toInstant(),
                LocalDateTime.parse(end).atZone(SEOUL).toInstant());
    }
}
