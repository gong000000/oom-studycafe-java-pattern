package cse.oom.team14.common;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class DataManager {
    private static final class Holder {
        static final DataManager INSTANCE = new DataManager();
    }

    private final Path dataDir;
    private final Map<Path, DataStore> stores = new ConcurrentHashMap<>();
    private final Map<Path, Object> locks = new ConcurrentHashMap<>();

    private DataManager() {
        this.dataDir = Path.of(System.getProperty("studycafe.data.dir", "data")).toAbsolutePath().normalize();
    }

    public static DataManager getInstance() {
        return Holder.INSTANCE;
    }

    public DataStore openStore() {
        return openStore(dataDir);
    }

    public DataStore openStore(Path directory) {
        if (directory == null) throw new IllegalArgumentException("data directory must not be null");
        Path normalized = directory.toAbsolutePath().normalize();
        return stores.computeIfAbsent(normalized,
                path -> new FileDataStore(path, lockFor(path)));
    }

    Object lockFor(Path directory) {
        return locks.computeIfAbsent(directory.toAbsolutePath().normalize(), key -> new Object());
    }

    public Path dataDir() {
        return dataDir;
    }
}
