package cse.oom.team14.booking;

import cse.oom.team14.pricing.TimeRange;

public record Reservation(String memberId, String seatKey, TimeRange period,
                           long seatFeeWon, String pricingPolicy) {
    public Reservation {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("회원 ID가 필요합니다.");
        }
        if (seatKey == null || seatKey.isBlank()) {
            throw new IllegalArgumentException("좌석 키가 필요합니다.");
        }
        if (period == null) {
            throw new IllegalArgumentException("예약 구간이 필요합니다.");
        }
        if (seatFeeWon < 0) {
            throw new IllegalArgumentException("좌석료는 음수일 수 없습니다.");
        }
        if (pricingPolicy == null || pricingPolicy.isBlank()) {
            throw new IllegalArgumentException("요금 정책 이름이 필요합니다.");
        }
    }
}
