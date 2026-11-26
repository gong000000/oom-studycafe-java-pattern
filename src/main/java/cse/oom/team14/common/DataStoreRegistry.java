package cse.oom.team14.common;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** 데이터 경로별 DataStore와 lock을 공유하는 전역 Registry다. */
public final class DataStoreRegistry {
    private static final DataStoreRegistry INSTANCE = new DataStoreRegistry();

    private static final class Entry {
        private final Object lock = new Object();
        private DataStore store;
    }

    private final Map<Path, Entry> entries = new HashMap<>();

    DataStoreRegistry() {
    }

    public static DataStoreRegistry instance() {
        return INSTANCE;
    }

    public synchronized DataStore open(Path directory) {
        if (directory == null) throw new IllegalArgumentException("data directory must not be null");
        Path normalized = directory.toAbsolutePath().normalize();
        Entry entry = entries.computeIfAbsent(normalized, path -> new Entry());
        if (entry.store == null) {
            entry.store = new FileDataStore(normalized, entry.lock);
        }
        return entry.store;
    }

    public synchronized void release(Path directory) {
        if (directory == null) throw new IllegalArgumentException("data directory must not be null");
        Entry entry = entries.get(directory.toAbsolutePath().normalize());
        if (entry != null) {
            entry.store = null;
        }
    }
}
