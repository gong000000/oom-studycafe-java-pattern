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
    void samePathReturnsTheSameStoreAndLock() {
        DataStoreRegistry registry = DataStoreRegistry.instance();
        Path directory = Path.of("build", "registry-test");

        DataStore first = registry.open(directory);
        DataStore second = registry.open(directory.resolve("."));

        assertSame(first, second);
        assertSame(registry.lockFor(directory), registry.lockFor(directory));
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
    void nullPathIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DataStoreRegistry.instance().open(null));
    }
}
