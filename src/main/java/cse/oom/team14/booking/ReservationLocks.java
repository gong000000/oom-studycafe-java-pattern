package cse.oom.team14.booking;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

public final class ReservationLocks {
    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    public <T> T withLock(String seatKey, Supplier<T> action) {
        if (seatKey == null || seatKey.isBlank()) throw new IllegalArgumentException("좌석 키가 필요합니다.");
        if (action == null) throw new IllegalArgumentException("작업이 필요합니다.");
        ReentrantLock lock = locks.computeIfAbsent(seatKey, key -> new ReentrantLock());
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
            if (!lock.hasQueuedThreads()) locks.remove(seatKey, lock);
        }
    }

    public void withLock(String seatKey, Runnable action) {
        withLock(seatKey, () -> {
            action.run();
            return null;
        });
    }
}
