package cse.oom.team14.reservation.model;

import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.TimeRange;
import java.io.Serializable;

public record Reservation(String memberId, String seatKey, TimeRange period, Charge charge)
        implements Serializable {
    private static final long serialVersionUID = 1L;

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
        if (charge == null) {
            throw new IllegalArgumentException("청구 정보가 필요합니다.");
        }
    }

    public long seatFeeWon() { return charge.feeWon(); }
    public String policyName() { return charge.policyName(); }
}
