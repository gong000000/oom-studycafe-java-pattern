package cse.oom.team14.pricing;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** 평일 해피아워 시간대 할인 정책이다. */
public record HappyHourDiscountPolicy(ZoneId zone, LocalTime startsAt, LocalTime endsAt, int discountPercent)
        implements DiscountPolicy {
    public HappyHourDiscountPolicy {
        if (zone == null || startsAt == null || endsAt == null || startsAt.equals(endsAt)) {
            throw new IllegalArgumentException("해피아워 시간대의 시작, 종료, 시간대가 필요합니다.");
        }
        discountPercent = DiscountPolicy.requirePercent(discountPercent);
    }

    @Override
    public boolean appliesTo(TimeRange reservation) {
        ZonedDateTime start = reservation.start().atZone(zone);
        ZonedDateTime end = reservation.end().atZone(zone);
        return start.toLocalDate().equals(end.toLocalDate())
                && !start.toLocalTime().isBefore(startsAt)
                && !end.toLocalTime().isAfter(endsAt);
    }

    @Override
    public int percent() { return discountPercent; }

    @Override
    public String label() { return "해피아워"; }
}
