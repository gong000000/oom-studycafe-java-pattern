package cse.oom.team14.pricing;

public final class DiscountDecorator implements PricingStrategy {
    private final PricingStrategy base;
    private final DiscountPolicy policy;

    public DiscountDecorator(PricingStrategy base, DiscountPolicy policy) {
        if (base == null) throw new IllegalArgumentException("기본 요금 전략이 필요합니다.");
        if (policy == null) throw new IllegalArgumentException("할인 정책이 필요합니다.");
        this.base = base;
        this.policy = policy;
    }

    @Override public String id() { return base.id(); }
    @Override public String displayName() { return base.displayName(); }
    @Override public Class<? extends TicketSelection> ticketType() { return base.ticketType(); }
    @Override public boolean supports(TicketSelection selection) { return base.supports(selection); }
    @Override public SeatSurchargePolicy seatSurchargePolicy() { return base.seatSurchargePolicy(); }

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

    @Override
    public PricingQuote calculateWithSurcharge(PricingRequest request) {
        return calculate(request).plusSurcharge(seatSurchargePolicy().surcharge(request));
    }
}
