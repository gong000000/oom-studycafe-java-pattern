package cse.oom.team14.pricing;

public record PricingQuote(Charge charge, long originalFeeWon, PricingRequest request) {
    public PricingQuote {
        if (charge == null) {
            throw new IllegalArgumentException("견적에 청구 정보가 필요합니다.");
        }
        if (originalFeeWon < 0) {
            throw new IllegalArgumentException("원가가 음수일 수 없습니다.");
        }
        if (request == null) {
            throw new IllegalArgumentException("견적에 요청 정보가 필요합니다.");
        }
    }

    public static PricingQuote of(String strategyId, String policyName, long feeWon, PricingRequest request) {
        if (feeWon < 0) throw new IllegalArgumentException("요금이 음수일 수 없습니다.");
        return new PricingQuote(new Charge(strategyId, policyName, feeWon), feeWon, request);
    }

    public String strategyId() { return charge.strategyId(); }
    public String policyName() { return charge.policyName(); }
    public long seatFeeWon() { return charge.feeWon(); }

    public PricingQuote plusSurcharge(long won) {
        if (won < 0) throw new IllegalArgumentException("좌석 추가 요금은 음수일 수 없습니다.");
        if (won == 0) return this;
        return new PricingQuote(new Charge(charge.strategyId(), charge.policyName(),
                Math.addExact(charge.feeWon(), won)), originalFeeWon, request);
    }

    public PricingQuote discounted(int percent, String label) {
        DiscountPolicy.requirePercent(percent);
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("할인 이름이 필요합니다.");
        }
        if (percent == 0) return this;
        long discount = Math.multiplyExact(originalFeeWon, percent) / 100;
        long fee = Math.max(0L, charge.feeWon() - discount);
        return new PricingQuote(new Charge(charge.strategyId(), charge.policyName() + " + " + label, fee),
                originalFeeWon, request);
    }
}
