package cse.oom.team14.pricing;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

public record NightPricingPolicy(ZoneId zone, LocalTime startsAt, LocalTime endsAt, int discountPercent) {
    public NightPricingPolicy {
        if (zone == null || startsAt == null || endsAt == null || startsAt.equals(endsAt)) {
            throw new IllegalArgumentException("심야 시간대의 시작, 종료, 시간대가 필요합니다.");
        }
        if (discountPercent < 0 || discountPercent > 100) {
            throw new IllegalArgumentException("할인율은 0~100%여야 합니다.");
        }
    }

    public static NightPricingPolicy demonstration() {
        return new NightPricingPolicy(ZoneId.of("Asia/Seoul"), LocalTime.of(22, 0), LocalTime.of(6, 0), 20);
    }

    boolean includes(TimeRange reservation) {
        LocalDate arrivalDate = reservation.start().atZone(zone).toLocalDate();
        return windowContains(arrivalDate, reservation) || windowContains(arrivalDate.minusDays(1), reservation);
    }

    private boolean windowContains(LocalDate startDate, TimeRange reservation) {
        LocalDate endDate = endsAt.isAfter(startsAt) ? startDate : startDate.plusDays(1);
        Instant windowStart = startDate.atTime(startsAt).atZone(zone).toInstant();
        Instant windowEnd = endDate.atTime(endsAt).atZone(zone).toInstant();
        return !reservation.start().isBefore(windowStart) && !reservation.end().isAfter(windowEnd);
    }
}
