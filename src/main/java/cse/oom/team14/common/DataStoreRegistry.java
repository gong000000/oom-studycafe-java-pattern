package cse.oom.team14.common;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

public final class DataStoreRegistry {
    private static final DataStoreRegistry INSTANCE = new DataStoreRegistry(FileDataStore::new);

    private final Map<Path, DataStore> stores = new ConcurrentHashMap<>();
    private final Map<Path, Object> locks = new ConcurrentHashMap<>();
    private final BiFunction<Path, Object, DataStore> factory;

    private DataStoreRegistry() {
        this(FileDataStore::new);
    }

    DataStoreRegistry(BiFunction<Path, Object, DataStore> factory) {
        if (factory == null) throw new IllegalArgumentException("factory must not be null");
        this.factory = factory;
    }

    public static DataStoreRegistry instance() {
        return INSTANCE;
    }

    public DataStore open(Path directory) {
        if (directory == null) throw new IllegalArgumentException("data directory must not be null");
        Path normalized = directory.toAbsolutePath().normalize();
        return stores.computeIfAbsent(normalized, path -> factory.apply(path, lockFor(path)));
    }

    void evict(Path directory) {
        if (directory == null) throw new IllegalArgumentException("data directory must not be null");
        Path normalized = directory.toAbsolutePath().normalize();
        stores.remove(normalized);
        locks.remove(normalized);
    }

    private Object lockFor(Path directory) {
        return locks.computeIfAbsent(directory.toAbsolutePath().normalize(), key -> new Object());
    }
}
