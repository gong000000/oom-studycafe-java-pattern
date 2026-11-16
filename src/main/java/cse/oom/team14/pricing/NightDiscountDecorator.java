package cse.oom.team14.pricing;

public final class NightDiscountDecorator implements PricingStrategy {
    private static final String LABEL = "심야할인";

    private final PricingStrategy base;
    private final NightPricingPolicy policy;

    public NightDiscountDecorator(PricingStrategy base, NightPricingPolicy policy) {
        if (base == null) throw new IllegalArgumentException("기본 요금 전략이 필요합니다.");
        if (policy == null) throw new IllegalArgumentException("심야 정책이 필요합니다.");
        this.base = base;
        this.policy = policy;
    }

    @Override public String id() { return base.id(); }
    @Override public String displayName() { return base.displayName() + " + " + LABEL; }
    @Override public Class<? extends TicketSelection> ticketType() { return base.ticketType(); }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        PricingQuote quote = base.calculate(request);
        if (!policy.includes(request.reservation())) {
            return quote;
        }
        long discountedFee = quote.seatFeeWon() * (100 - policy.discountPercent()) / 100;
        Charge charge = new Charge(quote.strategyId(), quote.policyName() + " + " + LABEL, discountedFee);
        return new PricingQuote(charge, request);
    }
}
