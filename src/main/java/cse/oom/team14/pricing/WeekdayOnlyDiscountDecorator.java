package cse.oom.team14.pricing;

import java.time.DayOfWeek;
import java.time.ZoneId;

public record WeekdayOnlyDiscountDecorator(ZoneId zone, DiscountPolicy base) implements DiscountPolicy {
    public WeekdayOnlyDiscountDecorator {
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        if (base == null) throw new IllegalArgumentException("기본 할인 정책이 필요합니다.");
    }

    @Override
    public boolean appliesTo(TimeRange reservation) {
        DayOfWeek day = reservation.start().atZone(zone).getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) return false;
        return base.appliesTo(reservation);
    }

    @Override
    public int percent() { return base.percent(); }

    @Override
    public long applyDiscount(long originalFeeWon, long currentFeeWon) {
        return base.applyDiscount(originalFeeWon, currentFeeWon);
    }

    @Override
    public String label() { return base.label(); }
}
