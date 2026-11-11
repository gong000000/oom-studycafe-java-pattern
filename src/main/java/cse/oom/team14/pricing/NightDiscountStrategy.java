package cse.oom.team14.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class NightDiscountStrategy implements PricingStrategy {
    private final NightPricingPolicy policy;

    public NightDiscountStrategy(NightPricingPolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("심야 정책이 필요합니다.");
        }
        this.policy = policy;
    }

    @Override public String id() { return "심야할인"; }

    @Override
    public boolean supports(PricingRequest request) {
        return request.selection() instanceof TicketSelection.SingleUse
                && policy.includes(request.reservation());
    }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        if (!(request.selection() instanceof TicketSelection.SingleUse ticket)) {
            throw new IllegalStateException("심야할인은 1회 이용권에만 적용됩니다.");
        }
        PricingCatalog.SingleUseOffer offer = PricingCatalog.singleUseOffer(ticket.hours());
        HourlyStrategy.requireWithinTicketLimit(request.reservation(), offer.hours());
        BigDecimal multiplier = BigDecimal.valueOf(100 - policy.discountPercent()).movePointLeft(2);
        long discountedFee = BigDecimal.valueOf(offer.priceWon()).multiply(multiplier)
                .setScale(0, RoundingMode.DOWN).longValueExact();
        return new PricingQuote(id(), discountedFee, request);
    }
}
