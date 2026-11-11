package cse.oom.team14.pricing;

import java.util.ArrayList;
import java.util.List;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;

public final class PricingService {
    private final List<PricingStrategy> strategies;

    public PricingService(List<PricingStrategy> strategies) {
        if (strategies == null || strategies.isEmpty()) {
            throw new IllegalArgumentException("요금 정책이 하나 이상 필요합니다.");
        }
        List<PricingStrategy> copy = new ArrayList<>();
        for (PricingStrategy strategy : strategies) {
            if (strategy == null) {
                throw new IllegalArgumentException("요금 정책이 비어 있습니다.");
            }
            copy.add(strategy);
        }
        this.strategies = List.copyOf(copy);
    }

    public PricingQuote quote(PricingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("요금 견적 요청이 필요합니다.");
        }
        for (PricingStrategy strategy : strategies) {
            if (strategy.supports(request)) {
                return strategy.calculate(request);
            }
        }
        throw new PricingRejectedException(UNSUPPORTED_TICKET);
    }

    public List<PricingStrategy> strategies() {
        return strategies;
    }
}
