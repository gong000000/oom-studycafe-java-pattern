package cse.oom.team14.pricing;

import java.util.OptionalLong;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.OUTSIDE_RESERVED_TIME;

/** Quotes seat fees from the selected ticket and the reserved interval. */
public final class PricingService {
    private final NightPricingPolicy nightPolicy;
    private final HourlyStrategy hourly = new HourlyStrategy();
    private final PricingStrategy nightDiscount;
    private final PricingStrategy flatRate = new FlatRateStrategy();

    public PricingService(NightPricingPolicy nightPolicy) {
        if (nightPolicy == null) {
            throw new IllegalArgumentException("심야 정책이 필요합니다.");
        }
        this.nightPolicy = nightPolicy;
        nightDiscount = new NightDiscountStrategy(nightPolicy.discountPercent(), hourly);
    }

    public PricingQuote quote(PricingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("요금 견적 요청이 필요합니다.");
        }
        PricingStrategy strategy = switch (request.selection()) {
            case TicketSelection.SingleUse ticket ->
                nightPolicy.includes(request.reservation()) ? nightDiscount : hourly;
            case TicketSelection.PeriodPass pass -> flatRate;
            case TicketSelection.TimeCredit credit -> flatRate;
        };
        return strategy.calculate(request);
    }

    /**
     * Returns the minutes to debit for the selected pass, or zero for other tickets.
     * For a time-credit quote the caller supplies the current balance of that pass.
     */
    public long validateUse(PricingQuote quote, TimeRange actual, OptionalLong currentCreditMinutes) {
        if (quote == null || actual == null || currentCreditMinutes == null) {
            throw new IllegalArgumentException("기존 견적, 실제 이용 구간, 잔여 시간 정보가 필요합니다.");
        }
        TicketSelection selection = quote.request().selection();
        if (selection instanceof TicketSelection.SingleUse ticket) {
            HourlyStrategy.requireWithinTicketLimit(actual, ticket.hours());
        }
        if (!quote.request().reservation().contains(actual)) {
            throw new PricingRejectedException(OUTSIDE_RESERVED_TIME);
        }
        if (!(selection instanceof TicketSelection.TimeCredit)) {
            return 0;
        }
        long remainingMinutes = currentCreditMinutes.orElse(-1);
        if (remainingMinutes < 0) {
            throw new IllegalArgumentException("선택한 시간충전권의 최신 잔여 시간이 필요합니다.");
        }
        return FlatRateStrategy.minutesWithinBalance(actual, remainingMinutes);
    }
}
