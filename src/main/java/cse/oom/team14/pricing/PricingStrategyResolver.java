package cse.oom.team14.pricing;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;

public final class PricingStrategyResolver {
    private final List<PricingStrategy> strategies;
    private final Map<Class<? extends TicketSelection>, PricingStrategy> byTicketType;

    public PricingStrategyResolver(List<PricingStrategy> strategies) {
        if (strategies == null || strategies.isEmpty()) {
            throw new IllegalArgumentException("요금 전략은 하나 이상 필요합니다.");
        }
        if (strategies.stream().anyMatch(strategy -> strategy == null)) {
            throw new IllegalArgumentException("요금 전략은 null일 수 없습니다.");
        }
        this.strategies = List.copyOf(strategies);
        this.byTicketType = indexByTicketType(this.strategies);
    }

    private static Map<Class<? extends TicketSelection>, PricingStrategy> indexByTicketType(
            List<PricingStrategy> strategies) {
        Map<Class<? extends TicketSelection>, PricingStrategy> indexed = new LinkedHashMap<>();
        for (PricingStrategy strategy : strategies) {
            Class<? extends TicketSelection> type = strategy.ticketType();
            if (type == null) continue;
            if (indexed.putIfAbsent(type, strategy) != null) {
                throw new IllegalArgumentException("같은 이용권 타입에 전략이 중복됩니다: " + type.getSimpleName());
            }
        }
        return Map.copyOf(indexed);
    }

    public PricingStrategy resolve(TicketSelection selection) {
        if (selection == null) {
            throw new IllegalArgumentException("이용권이 필요합니다.");
        }
        PricingStrategy typed = byTicketType.get(selection.getClass());
        if (typed != null) return typed;
        List<PricingStrategy> matches = strategies.stream()
                .filter(strategy -> strategy.supports(selection))
                .toList();
        if (matches.isEmpty()) {
            throw new PricingRejectedException(UNSUPPORTED_TICKET);
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("같은 이용권에 적용 가능한 요금 정책이 중복입니다: "
                    + matches.stream().map(PricingStrategy::id).toList());
        }
        return matches.get(0);
    }
}
