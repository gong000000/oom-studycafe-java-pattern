package cse.oom.team14.common;

import java.lang.reflect.Modifier;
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
    void closedPathGetsAFreshStore() {
        DataStoreRegistry registry = DataStoreRegistry.instance();
        Path directory = Path.of("build", "registry-close-test");

        DataStore first = registry.open(directory);
        registry.close(directory);
        DataStore second = registry.open(directory);

        assertNotSame(first, second);
    }

    @Test
    void constructorIsPrivateSoOnlyOneRegistryCanExist() {
        assertTrue(Modifier.isPrivate(DataStoreRegistry.class.getDeclaredConstructors()[0].getModifiers()));
    }

    @Test
    void nullPathIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> DataStoreRegistry.instance().open(null));
        assertThrows(IllegalArgumentException.class, () -> DataStoreRegistry.instance().close(null));
    }

    @Test
    void concurrentOpensOfTheSamePathShareOneStoreAndLock() throws Exception {
        DataStoreRegistry registry = DataStoreRegistry.instance();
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
