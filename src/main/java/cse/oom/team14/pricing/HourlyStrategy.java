package cse.oom.team14.pricing;

import java.time.Duration;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.TICKET_DURATION_EXCEEDED;

public final class HourlyStrategy implements PricingStrategy {
    @Override public String id() { return "시간제"; }

    @Override
    public boolean supports(PricingRequest request) {
        return request.selection() instanceof TicketSelection.SingleUse;
    }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        if (!(request.selection() instanceof TicketSelection.SingleUse ticket)) {
            throw new IllegalStateException("시간제 요금에는 1회 이용권이 필요합니다.");
        }
        PricingCatalog.SingleUseOffer offer = PricingCatalog.singleUseOffer(ticket.hours());
        requireWithinTicketLimit(request.reservation(), offer.hours());
        return new PricingQuote(id(), offer.priceWon(), request);
    }

    static void requireWithinTicketLimit(TimeRange range, int hours) {
        if (range.duration().compareTo(Duration.ofHours(hours)) > 0) {
            throw new PricingRejectedException(TICKET_DURATION_EXCEEDED);
        }
    }
}
