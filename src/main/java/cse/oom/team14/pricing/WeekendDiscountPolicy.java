package cse.oom.team14.pricing;

import java.time.DayOfWeek;
import java.time.ZoneId;

/** 주말 할인 정책이다. */
public record WeekendDiscountPolicy(ZoneId zone, int discountPercent) implements DiscountPolicy {
    public WeekendDiscountPolicy {
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        discountPercent = DiscountPolicy.requirePercent(discountPercent);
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
