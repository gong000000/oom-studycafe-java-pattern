package cse.oom.team14.reservation.model;

import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.TimeRange;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public record Reservation(String memberId, String seatKey, TimeRange period, Charge charge, String id)
        implements Serializable {
    private static final long serialVersionUID = 1L;

    public Reservation(String memberId, String seatKey, TimeRange period, Charge charge) {
        this(memberId, seatKey, period, charge, UUID.randomUUID().toString());
    }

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
        if (id == null) {
            // Files saved before reservation IDs were introduced have no ID field.
            String legacyKey = memberId.length() + ":" + memberId + seatKey.length()
                    + ":" + seatKey + ":" + period.start() + ":" + period.end();
            id = UUID.nameUUIDFromBytes(legacyKey.getBytes(StandardCharsets.UTF_8)).toString();
        }
        if (id.isBlank()) {
            throw new IllegalArgumentException("예약 ID가 필요합니다.");
        }
    }

    public long seatFeeWon() { return charge.feeWon(); }
    public String policyName() { return charge.policyName(); }
}
