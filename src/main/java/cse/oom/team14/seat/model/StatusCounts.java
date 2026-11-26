package cse.oom.team14.seat.model;

import cse.oom.team14.seat.state.SeatStatus;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** 좌석 상태별 개수를 계산한다. */
final class StatusCounts {
    private StatusCounts() {
    }

    static Map<SeatStatus, Integer> of(SeatStatus status) {
        if (status == null) throw new IllegalArgumentException("status must not be null");
        Map<SeatStatus, Integer> counts = zeros();
        counts.put(status, 1);
        return Collections.unmodifiableMap(counts);
    }

    static Map<SeatStatus, Integer> sum(Iterable<? extends SeatComponent> components) {
        Map<SeatStatus, Integer> total = zeros();
        for (SeatComponent component : components) {
            component.statusCounts().forEach((status, count) -> total.merge(status, count, Integer::sum));
        }
        return Collections.unmodifiableMap(total);
    }

    private static Map<SeatStatus, Integer> zeros() {
        Map<SeatStatus, Integer> counts = new EnumMap<>(SeatStatus.class);
        for (SeatStatus status : SeatStatus.values()) counts.put(status, 0);
        return counts;
    }
}
