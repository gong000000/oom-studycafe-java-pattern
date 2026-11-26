package cse.oom.team14.pricing;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/** 심야 시간대 할인 정책이다. */
public record NightDiscountPolicy(ZoneId zone, LocalTime startsAt, LocalTime endsAt, int discountPercent)
        implements DiscountPolicy {
    public NightDiscountPolicy {
        if (zone == null || startsAt == null || endsAt == null || startsAt.equals(endsAt)) {
            throw new IllegalArgumentException("심야 시간대의 시작, 종료, 시간대가 필요합니다.");
        }
        discountPercent = DiscountPolicy.requirePercent(discountPercent);
    }

    @Override
    public boolean appliesTo(TimeRange reservation) {
        LocalDate arrivalDate = reservation.start().atZone(zone).toLocalDate();
        return windowContains(arrivalDate, reservation) || windowContains(arrivalDate.minusDays(1), reservation);
    }

    @Override
    public int percent() { return discountPercent; }

    @Override
    public String label() { return "심야할인"; }

    private boolean windowContains(LocalDate startDate, TimeRange reservation) {
        LocalDate endDate = endsAt.isAfter(startsAt) ? startDate : startDate.plusDays(1);
        Instant windowStart = startDate.atTime(startsAt).atZone(zone).toInstant();
        Instant windowEnd = endDate.atTime(endsAt).atZone(zone).toInstant();
        return !reservation.start().isBefore(windowStart) && !reservation.end().isAfter(windowEnd);
    }
}
