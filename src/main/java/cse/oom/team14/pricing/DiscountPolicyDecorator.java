package cse.oom.team14.pricing;

/** 할인 정책을 감싸 공통 위임을 제공하는 Decorator 계약이다. */
public interface DiscountPolicyDecorator extends DiscountPolicy {
    DiscountPolicy base();

    @Override default int percent() { return base().percent(); }
    @Override default String label() { return base().label(); }
    @Override default long applyDiscount(long originalFeeWon, long currentFeeWon) {
        return base().applyDiscount(originalFeeWon, currentFeeWon);
    }
}
