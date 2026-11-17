package cse.oom.team14.pricing;

public final class TimeDiscountDecorator extends PricingDecorator {
    private final DiscountPolicy policy;

    public TimeDiscountDecorator(PricingStrategy base, DiscountPolicy policy) {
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
        return quote.discounted(policy.percent(), policy.label());
    }
}
