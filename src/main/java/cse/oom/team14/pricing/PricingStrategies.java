package cse.oom.team14.pricing;

import java.util.List;

/** 할인 정책 목록을 Decorator 체인으로 조립한다. */
public final class PricingStrategies {
    private PricingStrategies() { }

    public static PricingStrategy withStackedDiscounts(PricingStrategy base, List<DiscountPolicy> policies) {
        if (base == null) throw new IllegalArgumentException("기본 요금 전략이 필요합니다.");
        if (policies == null) throw new IllegalArgumentException("할인 정책 목록이 필요합니다.");
        for (DiscountPolicy policy : policies) {
            if (policy == null) throw new IllegalArgumentException("할인 정책은 null일 수 없습니다.");
        }
        PricingStrategy result = base;
        for (DiscountPolicy policy : List.copyOf(policies)) {
            result = new DiscountDecorator(result, policy);
        }
        return result;
    }
}
