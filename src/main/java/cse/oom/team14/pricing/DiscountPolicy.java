package cse.oom.team14.pricing;

/** 할인 적용 조건과 할인액 계산 계약이다. */
public interface DiscountPolicy {
    boolean appliesTo(TimeRange reservation);

    int percent();

    String label();

    default long applyDiscount(long originalFeeWon, long currentFeeWon) {
        if (originalFeeWon < 0 || currentFeeWon < 0) {
            throw new IllegalArgumentException("요금은 음수일 수 없습니다.");
        }
        long discount = Math.multiplyExact(originalFeeWon, requirePercent(percent())) / 100;
        return Math.max(0L, currentFeeWon - discount);
    }

    static int requirePercent(int percent) {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("할인율은 0~100%여야 합니다.");
        }
        return percent;
    }
}
