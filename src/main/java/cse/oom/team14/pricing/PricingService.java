package cse.oom.team14.pricing;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;

public final class PricingService implements PriceQuoter {
    private final Map<Class<?>, PricingStrategy> strategies;

    public PricingService(List<PricingStrategy> strategies) {
        if (strategies == null || strategies.isEmpty()) {
            throw new IllegalArgumentException("요금 정책이 하나 이상 필요합니다.");
        }
        Map<Class<?>, PricingStrategy> byType = new HashMap<>();
        for (PricingStrategy strategy : strategies) {
            Class<? extends TicketSelection> type = strategy.ticketType();
            if (type == TicketSelection.class) {
                throw new IllegalArgumentException("이용권 타입을 지정해야 합니다: " + strategy.id());
            }
            if (byType.putIfAbsent(type, strategy) != null) {
                throw new IllegalArgumentException("같은 이용권에 요금 정책이 중복됩니다: " + type.getSimpleName());
            }
        }
        this.strategies = Map.copyOf(byType);
    }

    @Override
    public PricingQuote quote(PricingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("요금 견적 요청이 필요합니다.");
        }
        PricingStrategy strategy = strategies.get(request.selection().getClass());
        if (strategy == null) {
            throw new PricingRejectedException(UNSUPPORTED_TICKET);
        }
        return strategy.calculate(request).plusSurcharge(request.seatSurcharge());
    }
}
