package cse.oom.team14.seat.model;

import java.io.Serializable;

/** 청소 완료 후 좌석 준비 키를 값 객체로 표현한다. */
public final class SeatReadiness implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final SeatReadiness NONE = new SeatReadiness(null);

    private final String readyKey;

    private SeatReadiness(String readyKey) {
        this.readyKey = readyKey;
    }

    public static SeatReadiness none() {
        return NONE;
    }

    public static SeatReadiness ready(String readyKey) {
        if (readyKey == null || readyKey.isBlank()) {
            throw new IllegalArgumentException("청소 기록 ID가 필요합니다.");
        }
        return new SeatReadiness(readyKey);
    }

    public boolean isReady() {
        return readyKey != null;
    }

    public String key() {
        return readyKey;
    }
}
