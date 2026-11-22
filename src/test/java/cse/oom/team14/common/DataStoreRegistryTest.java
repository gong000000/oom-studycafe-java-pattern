package cse.oom.team14.common;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataStoreRegistryTest {
    @Test
    void exposesASingleRegistryInstance() {
        assertSame(DataStoreRegistry.instance(), DataStoreRegistry.instance());
    }

    @Test
    void samePathReturnsTheSameStore() {
        DataStoreRegistry registry = DataStoreRegistry.instance();
        Path directory = Path.of("build", "registry-test");

        DataStore first = registry.open(directory);
        DataStore second = registry.open(directory.resolve("."));

        assertSame(first, second);
        assertTrue(first instanceof FileDataStore);
    }

    @Test
    void differentPathsGetDifferentStores() {
        DataStoreRegistry registry = DataStoreRegistry.instance();
        Path root = Path.of("build", "registry-test");

        DataStore a = registry.open(root.resolve("a"));
        DataStore b = registry.open(root.resolve("b"));

        assertNotSame(a, b);
        assertNotEquals(((FileDataStore) a).dataDir(), ((FileDataStore) b).dataDir());
    }

    @Test
    void evictedPathGetsAFreshStoreAndLock() {
        DataStoreRegistry registry = DataStoreRegistry.instance();
        Path directory = Path.of("build", "registry-evict-test");

        DataStore first = registry.open(directory);
        registry.evict(directory);
        DataStore second = registry.open(directory);

        assertNotSame(first, second);
    }

    @Test
    void nullPathIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DataStoreRegistry.instance().open(null));
        assertThrows(IllegalArgumentException.class, () -> DataStoreRegistry.instance().evict(null));
    }
}
