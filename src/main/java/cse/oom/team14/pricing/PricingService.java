package cse.oom.team14.pricing;

import java.util.List;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;

public final class PricingService implements PriceQuoter {
    private final List<PricingStrategy> strategies;

    public PricingService(List<PricingStrategy> strategies) {
        if (strategies == null || strategies.isEmpty()) {
            throw new IllegalArgumentException("요금 정책이 하나 이상 필요합니다.");
        }
        this.strategies = List.copyOf(strategies);       }

    @Override
    public PricingQuote quote(PricingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("요금 견적 요청이 필요합니다.");
        }
        List<PricingStrategy> matches = strategies.stream().filter(s -> s.supports(request)).toList();
        if (matches.isEmpty()) {
            throw new PricingRejectedException(UNSUPPORTED_TICKET);
        }
        if (matches.size() > 1) {
            throw new IllegalStateException("요금 정책이 겹칩니다: "
                    + matches.stream().map(PricingStrategy::id).toList());
        }
        return matches.get(0).calculate(request);
    }
}
