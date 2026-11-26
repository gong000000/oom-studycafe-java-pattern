package cse.oom.team14.pass;

import java.io.Serializable;
import java.time.Instant;

/** 정액권 사용 이력을 표현한다. */
public record PassUsage(String id, String passId, String reservationId, Instant usedAt)
        implements Serializable {
    private static final long serialVersionUID = 1L;

    public PassUsage {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("정액권 사용 ID가 필요합니다.");
        if (passId == null || passId.isBlank()) throw new IllegalArgumentException("정액권 ID가 필요합니다.");
        if (reservationId == null || reservationId.isBlank()) {
            throw new IllegalArgumentException("예약 ID가 필요합니다.");
        }
        if (usedAt == null) throw new IllegalArgumentException("사용 시각이 필요합니다.");
    }
}
