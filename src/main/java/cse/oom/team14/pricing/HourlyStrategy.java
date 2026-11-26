package cse.oom.team14.pricing;

import java.time.Duration;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.TICKET_DURATION_EXCEEDED;

/** 시간제 이용권의 요금을 계산한다. */
public final class HourlyStrategy extends TicketTypeStrategy<TicketSelection.SingleUse> {
    private final SingleUsePriceList prices;

    public HourlyStrategy(SingleUsePriceList prices) {
        super(TicketSelection.SingleUse.class);
        if (prices == null) throw new IllegalArgumentException("가격표가 필요합니다.");
        this.prices = prices;
    }

    @Override public String id() { return PricingIds.HOURLY; }
    @Override public String displayName() { return "시간제"; }

    @Override
    protected PricingQuote calculate(PricingRequest request, TicketSelection.SingleUse ticket) {
        long price = prices.singleUsePrice(ticket.hours());
        if (request.reservation().duration().compareTo(Duration.ofHours(ticket.hours())) > 0) {
            throw new PricingRejectedException(TICKET_DURATION_EXCEEDED);
        }
        return PricingQuote.of(id(), displayName(), price, request);
    }
}
