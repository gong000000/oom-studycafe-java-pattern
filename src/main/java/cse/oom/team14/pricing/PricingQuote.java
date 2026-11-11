package cse.oom.team14.pricing;

public record PricingQuote(String strategyId, long seatFeeWon, PricingRequest request) {
    public PricingQuote {
        if (strategyId == null || strategyId.isBlank()) {
            throw new IllegalArgumentException("요금 정책 이름이 필요합니다.");
        }
        if (seatFeeWon < 0) {
            throw new IllegalArgumentException("좌석료는 음수일 수 없습니다.");
        }
        if (request == null) {
            throw new IllegalArgumentException("견적에 요청 정보가 필요합니다.");
        }
    }
}
