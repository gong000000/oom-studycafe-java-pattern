package cse.oom.team14.pricing;

public final class DiscountDecorator extends PricingDecorator {
    private final DiscountPolicy policy;

    public DiscountDecorator(PricingStrategy base, DiscountPolicy policy) {
        super(base);
        if (policy == null) throw new IllegalArgumentException("할인 정책이 필요합니다.");
        this.policy = policy;
    }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        PricingQuote quote = base.calculate(request);
        if (!policy.appliesTo(request.reservation())) {
            return quote;
        }
        long discounted = policy.applyDiscount(quote.originalFeeWon(), quote.seatFeeWon());
        if (discounted == quote.seatFeeWon()) return quote;
        return quote.withDiscountedFee(discounted, policy.label());
    }
}
