package cse.oom.team14.pricing;

public interface DiscountPolicy {
    boolean appliesTo(TimeRange reservation);

    int percent();

    String label();

    static int requirePercent(int percent) {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("할인율은 0~100%여야 합니다.");
        }
        return percent;
    }
}
