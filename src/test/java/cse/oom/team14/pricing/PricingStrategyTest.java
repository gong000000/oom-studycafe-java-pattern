package cse.oom.team14.pricing;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.PERIOD_PASS_NOT_VALID;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.TICKET_DURATION_EXCEEDED;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingStrategyTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final String SEAT_KEY = "1F/A/1";
    private static final PriceList PRICES = StandardPriceList.standard();

    private final PricingService service = serviceWithNightDiscount(20);

    private static PricingService serviceWithNightDiscount(int discountPercent) {
        return new PricingService(List.of(
                new DiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(discountPercent)),
                new PeriodPassStrategy(PRICES)));
    }

    private static NightDiscountPolicy nightPolicy(int discountPercent) {
        return new NightDiscountPolicy(SEOUL, LocalTime.of(22, 0), LocalTime.of(6, 0), discountPercent);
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

        assertEquals("HOURLY", quote.strategyId());
        assertEquals("시간제 + 심야할인", quote.policyName());
        assertEquals(2_400, quote.seatFeeWon());
    }

    @Test
    void appliesTheDiscountPercentOfTheGivenPolicy() {
        var quote = serviceWithNightDiscount(10).quote(new PricingRequest(
                range("2026-11-10T22:00", "2026-11-11T00:00"), SEAT_KEY, new TicketSelection.SingleUse(4)));

        assertEquals("HOURLY", quote.strategyId());
        assertEquals("시간제 + 심야할인", quote.policyName());
        assertEquals(4_500, quote.seatFeeWon());
    }

    @Test
    void weekendDiscountAppliesOnSaturday() {
        var weekend = new DiscountDecorator(new HourlyStrategy(PRICES), new WeekendDiscountPolicy(SEOUL, 10));
        var quote = new PricingService(List.of(weekend, new PeriodPassStrategy(PRICES)))
                .quote(new PricingRequest(range("2026-11-14T10:00", "2026-11-14T12:00"),
                        SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("시간제 + 주말할인", quote.policyName());
        assertEquals(2_700, quote.seatFeeWon());
    }

    @Test
    void happyHourAppliesOnAWeekdayAfternoon() {
        var happyHour = new DiscountDecorator(new HourlyStrategy(PRICES),
                new HappyHourDiscountPolicy(SEOUL, LocalTime.of(14, 0), LocalTime.of(17, 0), 15));
        var quote = new PricingService(List.of(happyHour, new PeriodPassStrategy(PRICES)))
                .quote(new PricingRequest(range("2026-11-10T14:00", "2026-11-10T16:00"),
                        SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("시간제 + 해피아워", quote.policyName());
        assertEquals(2_550, quote.seatFeeWon());
    }

    @Test
    void happyHourDoesNotApplyOnTheWeekend() {
        var happyHour = new DiscountDecorator(new HourlyStrategy(PRICES),
                new WeekdayOnlyDiscountDecorator(SEOUL,
                        new HappyHourDiscountPolicy(SEOUL, LocalTime.of(14, 0), LocalTime.of(17, 0), 15)));
        var quote = new PricingService(List.of(happyHour, new PeriodPassStrategy(PRICES)))
                .quote(new PricingRequest(range("2026-11-14T14:00", "2026-11-14T16:00"),
                        SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("시간제", quote.policyName());
        assertEquals(3_000, quote.seatFeeWon());
    }

    @Test
    void weekdayOnlyPassesThroughOnWeekdays() {
        var policy = new WeekdayOnlyDiscountDecorator(SEOUL,
                new HappyHourDiscountPolicy(SEOUL, LocalTime.of(14, 0), LocalTime.of(17, 0), 15));

        assertTrue(policy.appliesTo(range("2026-11-10T14:00", "2026-11-10T16:00")));
        assertFalse(policy.appliesTo(range("2026-11-14T14:00", "2026-11-14T16:00")));
        assertEquals("해피아워", policy.label());
        assertEquals(15, policy.percent());
    }

    @Test
    void withStackedDiscountsAppliesPoliciesToTheOriginalFee() {
        var stacked = PricingStrategies.withStackedDiscounts(new HourlyStrategy(PRICES), List.of(
                new NightDiscountPolicy(SEOUL, LocalTime.of(22, 0), LocalTime.of(6, 0), 20),
                new WeekendDiscountPolicy(SEOUL, 10)));

        var quote = stacked.calculate(new PricingRequest(
                range("2026-11-14T22:00", "2026-11-15T00:00"), SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("시간제 + 심야할인 + 주말할인", quote.policyName());
        assertEquals(2_100, quote.seatFeeWon());
        assertEquals(3_000, quote.originalFeeWon());
    }

    @Test
    void seatSurchargeIsExcludedFromDiscounts() {
        var focus = cse.oom.team14.seat.model.SeatFactories.focusRoom().createSeat(5, 1, 1);
        var quote = service.quote(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                focus.getSeatKey(), new TicketSelection.SingleUse(2), focus.getSurchargeWon()));

        assertEquals("시간제 + 심야할인", quote.policyName());
        assertEquals(3_400, quote.seatFeeWon());
    }

    @Test
    void strategyNameStaysTheBaseNameWhileQuoteShowsAppliedDiscounts() {
        var decorated = new DiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20));

        assertEquals("시간제", decorated.displayName());

        var daytime = decorated.calculate(new PricingRequest(range("2026-11-10T10:00", "2026-11-10T12:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));
        assertEquals("시간제", daytime.policyName());
        assertEquals(3_000, daytime.seatFeeWon());
    }

    @Test
    void decoratorsComposeAcrossDifferentPolicies() {
        var decorated = new DiscountDecorator(
                new DiscountDecorator(new HourlyStrategy(PRICES),
                        new NightDiscountPolicy(SEOUL, LocalTime.of(22, 0), LocalTime.of(6, 0), 20)),
                new WeekendDiscountPolicy(SEOUL, 10));

        var quote = decorated.calculate(new PricingRequest(
                range("2026-11-14T22:00", "2026-11-15T00:00"), SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("시간제 + 심야할인 + 주말할인", quote.policyName());
        assertEquals(2_100, quote.seatFeeWon());
        assertEquals(3_000, quote.originalFeeWon());
    }

    @Test
    void stackedDiscountsApplyToTheOriginalFeeRegardlessOfOrder() {
        PricingStrategy flat = new PricingStrategy() {
            @Override public String id() { return "FLAT"; }
            @Override public String displayName() { return "정가"; }
            @Override public boolean supports(TicketSelection selection) { return true; }
            @Override public PricingQuote calculate(PricingRequest request) {
                return PricingQuote.of(id(), displayName(), 7, request);
            }
        };
        var request = new PricingRequest(range("2026-11-14T22:00", "2026-11-15T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2));
        var nightThenWeekend = PricingStrategies.withStackedDiscounts(flat,
                List.of(nightPolicy(15), new WeekendDiscountPolicy(SEOUL, 10)));
        var weekendThenNight = PricingStrategies.withStackedDiscounts(flat,
                List.of(new WeekendDiscountPolicy(SEOUL, 10), nightPolicy(15)));

        assertEquals(6, nightThenWeekend.calculate(request).seatFeeWon());
        assertEquals(6, weekendThenNight.calculate(request).seatFeeWon());
        assertEquals(7, nightThenWeekend.calculate(request).originalFeeWon());
    }

    @Test
    void periodPassStaysAtTheFixedPriceEvenInsideTheNightWindow() {
        var reservation = range("2026-11-14T22:00", "2026-11-15T00:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4, reservation);

        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));

        assertEquals(PricingIds.PERIOD_PASS, quote.strategyId());
        assertEquals("정액권", quote.policyName());
        assertEquals(120_000, quote.seatFeeWon());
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
        var pass = new TicketSelection.PeriodPass("period-1", 4, reservation);

        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY, pass));

        assertEquals(PricingIds.PERIOD_PASS, quote.strategyId());
        assertEquals("정액권", quote.policyName());
        assertEquals(120_000, quote.seatFeeWon());
    }

    @Test
    void rejectsAPeriodPassThatDoesNotCoverTheWholeReservation() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4,
                range("2026-11-10T11:00", "2026-11-11T11:00"));

        var rejection = assertThrows(PricingRejectedException.class,
                () -> service.quote(new PricingRequest(reservation, SEAT_KEY, pass)));

        assertEquals(PERIOD_PASS_NOT_VALID, rejection.reason());
    }

    @Test
    void rejectsATicketThatNoRegisteredStrategySupports() {
        var hourlyOnly = new PricingService(List.of(new HourlyStrategy(PRICES)));
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4, reservation);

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
                new DiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20)),
                new PeriodPassStrategy(PRICES)));
        var reversed = new PricingService(List.of(
                new PeriodPassStrategy(PRICES),
                new DiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20))));
        var request = new PricingRequest(range("2026-11-10T23:00", "2026-11-11T01:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2));

        assertEquals(forward.quote(request), reversed.quote(request));
        assertEquals(2_400, reversed.quote(request).seatFeeWon());
    }

    @Test
    void refusesAnAmbiguousConfigurationInsteadOfPickingByOrder() {
        var request = new PricingRequest(range("2026-11-10T23:00", "2026-11-11T01:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2));

        assertThrows(IllegalArgumentException.class, () -> new PricingService(List.of(
                new HourlyStrategy(PRICES),
                new DiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20)))));

        var single = new PricingService(List.of(new HourlyStrategy(PRICES), new PeriodPassStrategy(PRICES)));
        assertEquals(3_000, single.quote(request).seatFeeWon());
    }

    @Test
    void usesTheInjectedPriceListInsteadOfAGlobalTable() {
        var cheap = new StandardPriceList(java.util.Map.of(2, 1_000L), java.util.Map.of());
        var cheapService = new PricingService(List.of(
                new DiscountDecorator(new HourlyStrategy(cheap), nightPolicy(50)),
                new PeriodPassStrategy(cheap)));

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
    void theTimeDecoratorNeverDependsOnAnotherStrategyClass() {
        PricingStrategy flat = new PricingStrategy() {
            @Override public String id() { return "FLAT"; }
            @Override public String displayName() { return "정가"; }
            @Override public boolean supports(TicketSelection selection) {
                return selection instanceof TicketSelection.SingleUse;
            }
            @Override public PricingQuote calculate(PricingRequest r) {
                return PricingQuote.of(id(), displayName(), 10_000, r);
            }
        };
        var decorated = new DiscountDecorator(flat, nightPolicy(30));

        var quote = decorated.calculate(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals(7_000, quote.seatFeeWon());
        assertEquals("정가 + 심야할인", quote.policyName());
        assertTrue(decorated.supports(new TicketSelection.SingleUse(2)));
        assertFalse(decorated.supports(new TicketSelection.PeriodPass("p", 4,
                range("2026-11-10T10:00", "2026-11-10T12:00"))));
    }

    @Test
    void periodPassUsesAFixedPriceWithoutSeatSurcharge() {
        var focus = cse.oom.team14.seat.model.SeatFactories.focusRoom().createSeat(5, 1, 1);
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var pass = new TicketSelection.PeriodPass("period-1", 4, reservation);

        var quote = new PricingService(List.of(new PeriodPassStrategy(PRICES)))
                .quote(new PricingRequest(reservation, focus.getSeatKey(), pass, focus.getSurchargeWon()));

        assertEquals(120_000, quote.seatFeeWon());
        assertEquals(120_000, quote.originalFeeWon());
    }

    @Test
    void seatSurchargeIsAddedToTheSeatFee() {
        var focus = cse.oom.team14.seat.model.SeatFactories.focusRoom().createSeat(5, 1, 1);
        var request = new PricingRequest(range("2026-11-10T10:00", "2026-11-10T12:00"),
                focus.getSeatKey(), new TicketSelection.SingleUse(2), focus.getSurchargeWon());

        assertEquals(4_000, service.quote(request).seatFeeWon());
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
        assertEquals("HOURLY", new DiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20)).id());
    }

    @Test
    void decoratorsStackAndKeepTheBasePolicyName() {
        var stacked = new DiscountDecorator(
                new DiscountDecorator(new HourlyStrategy(PRICES), nightPolicy(20)), nightPolicy(10));

        var quote = stacked.calculate(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals(2_100, quote.seatFeeWon());
        assertEquals(3_000, quote.originalFeeWon());
        assertEquals("시간제 + 심야할인 + 심야할인", quote.policyName());
    }

    @Test
    void theDiscountedChargeKeepsTheBasePolicyNameForPersistence() {
        var quote = service.quote(new PricingRequest(range("2026-11-10T22:00", "2026-11-11T00:00"),
                SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals("시간제 + 심야할인", quote.charge().policyName());
    }

    @Test
    void aFixedAmountDiscountIsOwnedByThePolicyNotTheQuote() {
        DiscountPolicy fixed = new DiscountPolicy() {
            @Override public boolean appliesTo(TimeRange reservation) { return true; }
            @Override public int percent() { return 0; }
            @Override public long applyDiscount(long originalFeeWon, long currentFeeWon) {
                return Math.max(0, currentFeeWon - 1_000);
            }
            @Override public String label() { return "고정 할인"; }
        };
        var quote = new DiscountDecorator(new HourlyStrategy(PRICES), fixed)
                .calculate(new PricingRequest(range("2026-11-10T10:00", "2026-11-10T12:00"),
                        SEAT_KEY, new TicketSelection.SingleUse(2)));

        assertEquals(2_000, quote.seatFeeWon());
        assertEquals(3_000, quote.originalFeeWon());
        assertEquals("시간제 + 고정 할인", quote.policyName());
    }

    @Test
    void passRedemptionIsPricedThroughTheStrategyResolver() {
        var service = new PricingService(List.of(new HourlyStrategy(PRICES),
                new PeriodPassStrategy(PRICES), new PassRedemptionStrategy()));
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var quote = service.quote(new PricingRequest(reservation, SEAT_KEY,
                new TicketSelection.PassRedemption(), 1_000));

        assertEquals(PricingIds.PASS_REDEMPTION, quote.strategyId());
        assertEquals("정액권 사용", quote.policyName());
        assertEquals(0, quote.seatFeeWon());
    }

    @Test
    void aStrategyCalledDirectlyWithAnotherTicketTypeRejectsItInsteadOfFailingOnACast() {
        var reservation = range("2026-11-10T10:00", "2026-11-10T12:00");
        var single = new PricingRequest(reservation, SEAT_KEY, new TicketSelection.SingleUse(2));
        var pass = new PricingRequest(reservation, SEAT_KEY,
                new TicketSelection.PeriodPass("p", 4, reservation));

        assertEquals(UNSUPPORTED_TICKET, assertThrows(PricingRejectedException.class,
                () -> new HourlyStrategy(PRICES).calculate(pass)).reason());
        assertEquals(UNSUPPORTED_TICKET, assertThrows(PricingRejectedException.class,
                () -> new PeriodPassStrategy(PRICES).calculate(single)).reason());
    }
}
