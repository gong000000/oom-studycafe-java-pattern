package cse.oom.team14.option;

public record BaseUsagePrice(long priceWon, String description) implements UsagePrice {
    public BaseUsagePrice {
        if (priceWon < 0) throw new IllegalArgumentException("기본 금액은 음수일 수 없습니다.");
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("기본 금액 설명이 필요합니다.");
        }
    }
}
