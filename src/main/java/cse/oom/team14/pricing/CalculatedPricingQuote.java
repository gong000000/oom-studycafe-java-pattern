package cse.oom.team14.pricing;

record CalculatedPricingQuote(PricingQuote.Strategy strategy, long seatFeeWon, PricingRequest request)
        implements PricingQuote {
    CalculatedPricingQuote {
        if (strategy == null || request == null || seatFeeWon < 0) {
            throw new IllegalArgumentException("올바른 요금 전략, 좌석료, 예약 요청이 필요합니다.");
        }
    }
}
