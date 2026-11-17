package cse.oom.team14.pricing;

public final class TimeDiscountDecorator implements PricingStrategy {
    private final PricingStrategy base;
    private final DiscountPolicy policy;

    public TimeDiscountDecorator(PricingStrategy base, DiscountPolicy policy) {
        if (base == null) throw new IllegalArgumentException("기본 요금 전략이 필요합니다.");
        if (policy == null) throw new IllegalArgumentException("할인 정책이 필요합니다.");
        this.base = base;
        this.policy = policy;
    }

    @Override public String id() { return base.id(); }
    @Override public String displayName() { return base.displayName() + " + " + policy.label(); }

    @Override
    public boolean supports(TicketSelection selection) {
        return base.supports(selection);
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
