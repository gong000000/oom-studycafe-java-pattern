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

    public static PricingQuote of(String strategyId, String policyName, long feeWon, PricingRequest request) {
        return new PricingQuote(new Charge(strategyId, policyName, feeWon), request);
    }

    public String strategyId() { return charge.strategyId(); }
    public String policyName() { return charge.policyName(); }
    public long seatFeeWon() { return charge.feeWon(); }

    public PricingQuote plusSurcharge(long won) {
        if (won < 0) throw new IllegalArgumentException("좌석 추가 요금은 음수일 수 없습니다.");
        if (won == 0) return this;
        return new PricingQuote(new Charge(charge.strategyId(), charge.policyName(),
                Math.addExact(charge.feeWon(), won)), request);
    }

    public PricingQuote discounted(int percent, String label) {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("할인율은 0~100%여야 합니다.");
        }
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("할인 이름이 필요합니다.");
        }
        if (percent == 0) return this;
        long fee = Math.multiplyExact(charge.feeWon(), 100L - percent) / 100;
        return new PricingQuote(new Charge(charge.strategyId(), charge.policyName() + " + " + label, fee), request);
    }
}
