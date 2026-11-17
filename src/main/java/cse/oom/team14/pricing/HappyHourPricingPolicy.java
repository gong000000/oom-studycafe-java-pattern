package cse.oom.team14.pricing;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public record HappyHourPricingPolicy(ZoneId zone, LocalTime startsAt, LocalTime endsAt, int discountPercent)
        implements DiscountPolicy {
    public HappyHourPricingPolicy {
        if (zone == null || startsAt == null || endsAt == null || startsAt.equals(endsAt)) {
            throw new IllegalArgumentException("해피아워 시간대의 시작, 종료, 시간대가 필요합니다.");
        }
        if (discountPercent < 0 || discountPercent > 100) {
            throw new IllegalArgumentException("할인율은 0~100%여야 합니다.");
        }
    }

    @Override
    public boolean appliesTo(TimeRange reservation) {
        ZonedDateTime start = reservation.start().atZone(zone);
        ZonedDateTime end = reservation.end().atZone(zone);
        DayOfWeek day = start.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) return false;
        return start.toLocalDate().equals(end.toLocalDate())
                && !start.toLocalTime().isBefore(startsAt)
                && !end.toLocalTime().isAfter(endsAt);
    }

    @Override
    public int percent() { return discountPercent; }

    @Override
    public String label() { return "해피아워"; }
}
