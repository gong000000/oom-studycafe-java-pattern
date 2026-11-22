package cse.oom.team14.reservation.model;

import cse.oom.team14.pricing.TimeRange;
import java.io.Serializable;
import java.time.Instant;

public record ReservationHistoryEntry(String id, String memberId, String seatKey, TimeRange period,
                                      long feeWon, String policyName, ReservationAction action,
                                      Instant recordedAt, String reservationId) implements Serializable {
    private static final long serialVersionUID = 1L;

    public ReservationHistoryEntry {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("이력 ID가 필요합니다.");
        // 예약 ID가 없는 기존 저장본도 읽을 수 있도록 null을 허용한다.
        if (reservationId != null && reservationId.isBlank()) {
            throw new IllegalArgumentException("예약 ID는 빈 값일 수 없습니다.");
        }
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        if (seatKey == null || seatKey.isBlank()) throw new IllegalArgumentException("좌석 키가 필요합니다.");
        if (period == null || action == null || recordedAt == null) {
            throw new IllegalArgumentException("예약 이력 정보가 필요합니다.");
        }
        if (feeWon < 0) throw new IllegalArgumentException("예약 금액은 음수일 수 없습니다.");
        if (policyName == null || policyName.isBlank()) {
            throw new IllegalArgumentException("요금 정책명이 필요합니다.");
        }
    }
}
