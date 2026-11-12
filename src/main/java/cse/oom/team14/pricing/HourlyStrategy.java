package cse.oom.team14.pricing;

import java.time.Duration;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.TICKET_DURATION_EXCEEDED;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;

public final class HourlyStrategy implements PricingStrategy {
    private final SingleUsePriceList prices;

    public HourlyStrategy(SingleUsePriceList prices) {
        if (prices == null) throw new IllegalArgumentException("가격표가 필요합니다.");
        this.prices = prices;
    }

    @Override public String id() { return "HOURLY"; }
    @Override public String displayName() { return "시간제"; }

    @Override
    public boolean supports(PricingRequest request) {
        return request.selection() instanceof TicketSelection.SingleUse;
    }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        if (!(request.selection() instanceof TicketSelection.SingleUse ticket)) {
            throw new PricingRejectedException(UNSUPPORTED_TICKET);
        }
        long price = prices.singleUsePrice(ticket.hours());
        if (request.reservation().duration().compareTo(Duration.ofHours(ticket.hours())) > 0) {
            throw new PricingRejectedException(TICKET_DURATION_EXCEEDED);
        }
        return PricingQuote.of(this, price, request);
    }
}
