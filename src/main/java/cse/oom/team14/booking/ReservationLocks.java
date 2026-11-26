package cse.oom.team14.booking;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/** 좌석 키별 ReentrantLock을 보관해 같은 좌석의 동시 변경을 직렬화한다. */
public final class ReservationLocks {
    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

/** 좌석 키별 ReentrantLock을 획득한 뒤 작업을 실행한다. */
    public <T> T withLock(String seatKey, Supplier<T> action) {
        if (seatKey == null || seatKey.isBlank()) throw new IllegalArgumentException("좌석 키가 필요합니다.");
        if (action == null) throw new IllegalArgumentException("작업이 필요합니다.");
        ReentrantLock lock = locks.computeIfAbsent(seatKey, key -> new ReentrantLock());
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    public void withLock(String seatKey, Runnable action) {
        if (action == null) throw new IllegalArgumentException("작업이 필요합니다.");
        withLock(seatKey, () -> {
            action.run();
            return null;
        });
    }
}
