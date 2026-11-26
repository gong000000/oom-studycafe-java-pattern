package cse.oom.team14.pricing;

import java.time.DayOfWeek;
import java.time.ZoneId;

/** 평일 조건을 추가하는 할인 정책 Decorator다. */
public record WeekdayOnlyDiscountDecorator(ZoneId zone, DiscountPolicy base)
        implements DiscountPolicyDecorator {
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
}
