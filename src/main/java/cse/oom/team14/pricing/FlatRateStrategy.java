package cse.oom.team14.pricing;

import java.time.Duration;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.ASSIGNED_SEAT_MISMATCH;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.INSUFFICIENT_TIME_CREDIT;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.PERIOD_PASS_NOT_VALID;

final class FlatRateStrategy implements PricingStrategy {
    @Override
    public PricingQuote calculate(PricingRequest request) {
        switch (request.selection()) {
            case TicketSelection.PeriodPass pass -> validatePeriodPass(request, pass);
            case TicketSelection.TimeCredit credit -> minutesWithinBalance(request.reservation(), credit.remainingMinutes());
            case TicketSelection.SingleUse ticket -> throw new IllegalArgumentException("정액권이 필요합니다.");
        }
        return new CalculatedPricingQuote(PricingQuote.Strategy.FLAT_RATE, 0, request);
    }

    private void validatePeriodPass(PricingRequest request, TicketSelection.PeriodPass pass) {
        if (!pass.validity().contains(request.reservation())) {
            throw new PricingRejectedException(PERIOD_PASS_NOT_VALID);
        }
        if (pass.assignedSeatKey().filter(key -> !key.equals(request.seatKey())).isPresent()) {
            throw new PricingRejectedException(ASSIGNED_SEAT_MISMATCH);
        }
    }

    static long minutesWithinBalance(TimeRange use, long remainingMinutes) {
        Duration elapsed = use.duration();
        long minutes = elapsed.toMinutes();
        if (!elapsed.minusMinutes(minutes).isZero()) {
            minutes++;
        }
        if (minutes > remainingMinutes) {
            throw new PricingRejectedException(INSUFFICIENT_TIME_CREDIT);
        }
        return minutes;
    }
}
