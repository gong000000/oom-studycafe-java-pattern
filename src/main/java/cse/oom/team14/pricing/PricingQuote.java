package cse.oom.team14.pricing;

public record PricingQuote(Charge charge, PricingRequest request) {
    public PricingQuote {
        if (charge == null) {
            throw new IllegalArgumentException("견적에 청구 정보가 필요합니다.");
        }
        if (request == null) {
            throw new IllegalArgumentException("견적에 요청 정보가 필요합니다.");
        }
    }

    public static PricingQuote of(PricingStrategy strategy, long feeWon, PricingRequest request) {
        return new PricingQuote(new Charge(strategy.id(), strategy.displayName(), feeWon), request);
    }

    public String strategyId() { return charge.strategyId(); }
    public String policyName() { return charge.policyName(); }
    public long seatFeeWon() { return charge.feeWon(); }
}
