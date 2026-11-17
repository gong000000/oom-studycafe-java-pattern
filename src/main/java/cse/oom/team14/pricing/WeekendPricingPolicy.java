package cse.oom.team14.pricing;

import java.time.DayOfWeek;
import java.time.ZoneId;

public record WeekendPricingPolicy(ZoneId zone, int discountPercent) implements DiscountPolicy {
    public WeekendPricingPolicy {
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        if (discountPercent < 0 || discountPercent > 100) {
            throw new IllegalArgumentException("할인율은 0~100%여야 합니다.");
        }
    }

    @Override
    public boolean appliesTo(TimeRange reservation) {
        DayOfWeek day = reservation.start().atZone(zone).getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    @Override
    public int percent() { return discountPercent; }

    @Override
    public String label() { return "주말할인"; }
}
