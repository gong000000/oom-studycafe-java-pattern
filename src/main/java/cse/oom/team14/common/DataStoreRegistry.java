package cse.oom.team14.common;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

public final class DataStoreRegistry {
    private static final DataStoreRegistry INSTANCE = new DataStoreRegistry(FileDataStore::new);

    private static final class Entry {
        private final Object lock = new Object();
        private DataStore store;
    }

    private final Map<Path, Entry> entries = new ConcurrentHashMap<>();
    private final BiFunction<Path, Object, DataStore> factory;

    private DataStoreRegistry(BiFunction<Path, Object, DataStore> factory) {
        if (factory == null) throw new IllegalArgumentException("factory must not be null");
        this.factory = factory;
    }

    public static DataStoreRegistry instance() {
        return INSTANCE;
    }

    public synchronized DataStore open(Path directory) {
        if (directory == null) throw new IllegalArgumentException("data directory must not be null");
        Path normalized = directory.toAbsolutePath().normalize();
        Entry entry = entries.computeIfAbsent(normalized, path -> new Entry());
        if (entry.store == null) {
            entry.store = factory.apply(normalized, entry.lock);
        }
        return entry.store;
    }

    public synchronized void close(Path directory) {
        if (directory == null) throw new IllegalArgumentException("data directory must not be null");
        Entry entry = entries.get(directory.toAbsolutePath().normalize());
        if (entry != null) {
            entry.store = null;
        }
    }
}
