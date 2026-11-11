package cse.oom.team14.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class NightDiscountStrategy implements PricingStrategy {
    private final int discountPercent;
    private final HourlyStrategy hourly;

    NightDiscountStrategy(int discountPercent, HourlyStrategy hourly) {
        this.discountPercent = discountPercent;
        this.hourly = hourly;
    }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        long baseFee = hourly.calculate(request).seatFeeWon();
        BigDecimal priceMultiplier = BigDecimal.valueOf(100 - discountPercent).movePointLeft(2);
        long discountedFee = BigDecimal.valueOf(baseFee).multiply(priceMultiplier)
                .setScale(0, RoundingMode.DOWN).longValueExact();
        return new CalculatedPricingQuote(PricingQuote.Strategy.NIGHT_DISCOUNT, discountedFee, request);
    }
}
