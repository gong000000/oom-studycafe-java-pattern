package cse.oom.team14.pricing;

import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;

/** 시작·종료 시각으로 예약 구간을 표현한다. */
public record TimeRange(Instant start, Instant end) implements Serializable {
    private static final long serialVersionUID = 1L;

    public TimeRange {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("종료 시각은 시작 시각보다 뒤여야 합니다.");
        }
    }

    public Duration duration() {
        return Duration.between(start, end);
    }

    boolean contains(TimeRange other) {
        return !other.start().isBefore(start) && !other.end().isAfter(end);
    }
}
