package cse.oom.team14.pricing;

import java.util.List;

/** 이용권 전략과 좌석 추가 요금을 조합해 견적을 만든다. */
public final class PricingService implements PriceQuoter {
    private final PricingStrategyResolver resolver;

    public PricingService(List<PricingStrategy> strategies) {
        this.resolver = new PricingStrategyResolver(strategies);
    }

    @Override
/** 이용권 전략과 좌석 추가 요금을 합쳐 견적을 만든다. */
    public PricingQuote quote(PricingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("요금 견적 요청이 필요합니다.");
        }
        PricingStrategy strategy = resolver.resolve(request.selection());
        return strategy.calculate(request)
                .plusSurcharge(strategy.seatSurchargePolicy().surcharge(request));
    }
}
