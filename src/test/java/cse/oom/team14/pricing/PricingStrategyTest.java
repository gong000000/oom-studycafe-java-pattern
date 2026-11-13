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
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingStrategyTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String SEAT_KEY = "1F/A/1";
    private static final PriceList PRICES = StandardPriceList.standard();

    private final PricingService service = serviceWithNightDiscount(20);

    private static PricingService serviceWithNightDiscount(int discountPercent) {
        return new PricingService(List.of(
                new NightDiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(discountPercent)),
                new PeriodPassStrategy(PRICES)));
    }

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

        assertEquals("HOURLY", quote.strategyId());
        assertEquals("시간제", quote.policyName());
        assertEquals(3_000, quote.seatFeeWon());
    }

    @Test
    void discountsAReservationFullyInsideTheNightWindow() {
        var quote = service.quote(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("NIGHT_DISCOUNT", quote.strategyId());
        assertEquals("시간제 + 심야할인", quote.policyName());
        assertEquals(2_400, quote.seatFeeWon());
    }

    @Test
    void appliesTheDiscountPercentOfTheGivenPolicy() {
        var quote = serviceWithNightDiscount(10).quote(new PricingRequest(
                range("2026-11-10T22:00", "2026-11-11T00:00"), SEAT_KEY, new TicketSelection.SingleUse(4)));

        assertEquals("NIGHT_DISCOUNT", quote.strategyId());
        assertEquals("시간제 + 심야할인", quote.policyName());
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
    void rejectsATooLongReservationEvenInsideTheNightWindow() {
        var request = new PricingRequest(range("2026-11-10T22:00", "2026-11-11T01:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2));

        var rejection = assertThrows(PricingRejectedException.class, () -> service.quote(request));

        assertEquals(TICKET_DURATION_EXCEEDED, rejection.reason());
    }

    @Test
    void chargesThePeriodPassPriceWhenThePassCoversTheReservation() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4, reservation, Optional.empty());

        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));

        assertEquals("PERIOD_PASS", quote.strategyId());
        assertEquals("정액권", quote.policyName());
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
        var hourlyOnly = new PricingService(List.of(new HourlyStrategy(PRICES)));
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

    @Test
    void theRegistrationOrderDoesNotChangeTheQuote() {
        var forward = new PricingService(List.of(
                new NightDiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20)),
                new PeriodPassStrategy(PRICES)));
        var reversed = new PricingService(List.of(
                new PeriodPassStrategy(PRICES),
                new NightDiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20))));
        var request = new PricingRequest(range("2026-11-10T23:00", "2026-11-11T01:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2));

        assertEquals(forward.quote(request), reversed.quote(request));
        assertEquals(2_400, reversed.quote(request).seatFeeWon());
    }

    @Test
    void refusesAnAmbiguousConfigurationInsteadOfPickingByOrder() {
        var overlapping = new PricingService(List.of(
                new HourlyStrategy(PRICES),
                new NightDiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20))));
        var request = new PricingRequest(range("2026-11-10T23:00", "2026-11-11T01:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2));

        assertThrows(IllegalStateException.class, () -> overlapping.quote(request));
    }

    @Test
    void usesTheInjectedPriceListInsteadOfAGlobalTable() {
        var cheap = new StandardPriceList(java.util.Map.of(2, 1_000L), java.util.Map.of());
        var cheapService = new PricingService(List.of(
                new NightDiscountDecorator(new HourlyStrategy(cheap), nightPolicy(50))));

        var daytime = cheapService.quote(new PricingRequest(range("2026-11-10T10:00", "2026-11-10T12:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));
        var night = cheapService.quote(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals(1_000, daytime.seatFeeWon());
        assertEquals(500, night.seatFeeWon());
    }

    @Test
    void rejectsATicketTheInjectedPriceListDoesNotSell() {
        var cheap = new StandardPriceList(java.util.Map.of(2, 1_000L), java.util.Map.of());
        var request = new PricingRequest(range("2026-11-10T10:00", "2026-11-10T13:00"),
                SEAT_KEY, new TicketSelection.SingleUse(3));

        assertThrows(IllegalArgumentException.class, () -> new HourlyStrategy(cheap).calculate(request));
    }

    @Test
    void theNightDiscountNeverDependsOnAnotherStrategyClass() {
                PricingStrategy flat = new PricingStrategy() {
            @Override public String id() { return "FLAT"; }
            @Override public String displayName() { return "정가"; }
            @Override public boolean supports(PricingRequest r) { return true; }
            @Override public PricingQuote calculate(PricingRequest r) { return PricingQuote.of(id(), displayName(), 10_000, r); }
        };
        var decorated = new NightDiscountDecorator(flat, nightPolicy(30));

        var quote = decorated.calculate(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals(7_000, quote.seatFeeWon());
        assertEquals("정가 + 심야할인", quote.policyName());
        assertTrue(decorated.supports(new PricingRequest(range("2026-11-10T10:00", "2026-11-10T12:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2))));
    }

    @Test
    void theStandardPriceListExposesWhatItSells() {
        assertEquals(List.of(2, 3, 4, 6, 9, 12), PRICES.singleUseHours());
        assertEquals(List.of(4, 8, 12), PRICES.periodPassWeeks());
        assertEquals(10_000, PRICES.singleUsePrice(12));
        assertEquals(227_500, PRICES.periodPassPrice(8));
    }

    @Test
    void strategyIdsAreStableCodesNotDisplayText() {
        assertEquals("HOURLY", new HourlyStrategy(PRICES).id());
        assertEquals("PERIOD_PASS", new PeriodPassStrategy(PRICES).id());
        assertEquals("NIGHT_DISCOUNT", new NightDiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20)).id());
    }

    @Test
    void decoratorsStackAndKeepTheBasePolicyName() {
        var stacked = new NightDiscountDecorator(
                new NightDiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20)), nightPolicy(10));

        var quote = stacked.calculate(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals(2_160, quote.seatFeeWon());
        assertEquals("시간제 + 심야할인 + 심야할인", quote.policyName());
    }

    @Test
    void theDiscountedChargeKeepsTheBasePolicyNameForPersistence() {
        var quote = service.quote(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("시간제 + 심야할인", quote.charge().policyName());
    }

    @Test
    void aStrategyCalledDirectlyWithAnotherTicketTypeRejectsItInsteadOfFailingOnACast() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var single = new PricingRequest(reservation, SEAT_KEY, new TicketSelection.SingleUse(2));
        var pass = new PricingRequest(reservation, SEAT_KEY,
                new TicketSelection.PeriodPass("p", 4, reservation, Optional.empty()));

        assertEquals(UNSUPPORTED_TICKET, assertThrows(PricingRejectedException.class,
                () -> new HourlyStrategy(PRICES).calculate(pass)).reason());
        assertEquals(UNSUPPORTED_TICKET, assertThrows(PricingRejectedException.class,
                () -> new PeriodPassStrategy(PRICES).calculate(single)).reason());
    }

    @Test
    void aNewTicketTypeCanBeAddedWithoutTouchingExistingCode() {
        record DayPass(int days) implements TicketSelection { }
        PricingStrategy dayPassStrategy = new PricingStrategy() {
            @Override public String id() { return "DAY_PASS"; }
            @Override public String displayName() { return "일일권"; }
            @Override public boolean supports(PricingRequest r) { return r.selection() instanceof DayPass; }
            @Override public PricingQuote calculate(PricingRequest r) { return PricingQuote.of(id(), displayName(), 15_000, r); }
        };
        var extended = new PricingService(List.of(
                new NightDiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20)), dayPassStrategy));

        var quote = extended.quote(new PricingRequest(range("2026-11-10T10:00", "2026-11-10T20:00"),
                SEAT_KEY, new DayPass(1)));

        assertEquals("DAY_PASS", quote.strategyId());
        assertEquals(15_000, quote.seatFeeWon());
    }
}
