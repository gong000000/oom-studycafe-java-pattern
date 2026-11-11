package cse.oom.team14.pricing;

import java.time.Duration;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.TICKET_DURATION_EXCEEDED;

final class HourlyStrategy implements PricingStrategy {
    @Override
    public PricingQuote calculate(PricingRequest request) {
        var selection = (TicketSelection.SingleUse) request.selection();
        var offer = PricingCatalog.singleUseOffer(selection.hours());
        requireWithinTicketLimit(request.reservation(), offer.hours());
        return new CalculatedPricingQuote(PricingQuote.Strategy.HOURLY, offer.priceWon(), request);
    }

    static void requireWithinTicketLimit(TimeRange range, int hours) {
        if (range.duration().compareTo(Duration.ofHours(hours)) > 0) {
            throw new PricingRejectedException(TICKET_DURATION_EXCEEDED);
        }
    }
}
