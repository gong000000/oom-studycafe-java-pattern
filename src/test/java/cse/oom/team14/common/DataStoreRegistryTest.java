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
        DataStoreRegistry registry = new DataStoreRegistry();
        Path directory = Path.of("build", "registry-test");

        DataStore first = registry.open(directory);
        DataStore second = registry.open(directory.resolve("."));

        assertSame(first, second);
        assertTrue(first instanceof FileDataStore);
    }

    @Test
    void differentPathsGetDifferentStores() {
        DataStoreRegistry registry = new DataStoreRegistry();
        Path root = Path.of("build", "registry-test");

        DataStore a = registry.open(root.resolve("a"));
        DataStore b = registry.open(root.resolve("b"));

        assertNotSame(a, b);
        assertNotEquals(((FileDataStore) a).dataDir(), ((FileDataStore) b).dataDir());
    }

    @Test
    void releasedPathGetsAFreshStore() {
        DataStoreRegistry registry = new DataStoreRegistry();
        Path directory = Path.of("build", "registry-release-test");

        DataStore first = registry.open(directory);
        registry.release(directory);
        DataStore second = registry.open(directory);

        assertNotSame(first, second);
    }

    @Test
    void packagePrivateConstructorAllowsIsolatedRegistries() {
        DataStoreRegistry first = new DataStoreRegistry();
        DataStoreRegistry second = new DataStoreRegistry();
        Path directory = Path.of("build", "registry-isolated-test");

        assertNotSame(first, second);
        assertNotSame(first.open(directory), second.open(directory));
    }

    @Test
    void nullPathIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new DataStoreRegistry().open(null));
        assertThrows(IllegalArgumentException.class, () -> new DataStoreRegistry().release(null));
    }

    @Test
    void concurrentOpensOfTheSamePathShareOneStoreAndLock() throws Exception {
        DataStoreRegistry registry = new DataStoreRegistry();
        Path directory = Path.of("build", "registry-concurrent-test");
        var start = new java.util.concurrent.CountDownLatch(1);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> {
                start.await();
                return registry.open(directory);
            });
            var second = pool.submit(() -> {
                start.await();
                return registry.open(directory);
            });
            start.countDown();

            assertSame(first.get(), second.get());
        } finally {
            pool.shutdownNow();
        }
    }
}
