package cse.oom.team14.pricing;

import java.util.List;

public final class PricingService implements PriceQuoter {
    private final PricingStrategyResolver resolver;

    public PricingService(List<PricingStrategy> strategies) {
        this.resolver = new PricingStrategyResolver(strategies);
    }

    @Override
    public PricingQuote quote(PricingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("요금 견적 요청이 필요합니다.");
        }
        PricingStrategy strategy = resolver.resolve(request.selection());
        return strategy.calculate(request)
                .plusSurcharge(strategy.seatSurchargePolicy().surcharge(request));
    }
}
