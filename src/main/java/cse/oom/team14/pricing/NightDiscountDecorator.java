package cse.oom.team14.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class NightDiscountDecorator implements PricingStrategy {
    private final PricingStrategy base;
    private final NightPricingPolicy policy;

    public NightDiscountDecorator(PricingStrategy base, NightPricingPolicy policy) {
        if (base == null) throw new IllegalArgumentException("기본 요금 전략이 필요합니다.");
        if (policy == null) throw new IllegalArgumentException("심야 정책이 필요합니다.");
        this.base = base;
        this.policy = policy;
    }

    @Override public String id() { return "NIGHT_DISCOUNT"; }
    @Override public String displayName() { return "심야할인"; }

    @Override
    public boolean supports(PricingRequest request) {
        return base.supports(request);
    }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        PricingQuote quote = base.calculate(request);
        if (!policy.includes(request.reservation())) {
            return quote;
        }
        BigDecimal multiplier = BigDecimal.valueOf(100 - policy.discountPercent()).movePointLeft(2);
        long discountedFee = BigDecimal.valueOf(quote.seatFeeWon()).multiply(multiplier)
                .setScale(0, RoundingMode.DOWN).longValueExact();
        return PricingQuote.of(this, discountedFee, request);
    }
}
