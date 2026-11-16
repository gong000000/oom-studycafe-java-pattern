package cse.oom.team14.common;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataManagerTest {
    @Test
    void getInstanceReturnsTheSameSingleton() {
        DataManager a = DataManager.getInstance();
        DataManager b = DataManager.getInstance();
        assertSame(a, b);
    }

    @Test
    void singletonOwnsTheDataStore() {
        DataManager manager = DataManager.getInstance();
        assertSame(manager.openStore(), manager.openStore());
        assertTrue(manager.openStore() instanceof FileDataStore);
    }

    @Test
    void getInstanceIsThreadSafe() throws Exception {
        int n = 32;
        DataManager[] results = new DataManager[n];
        Thread[] threads = new Thread[n];
        for (int i = 0; i < n; i++) {
            final int idx = i;
            threads[i] = new Thread(() -> results[idx] = DataManager.getInstance());
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
        for (DataManager result : results) assertSame(results[0], result);
    }

    @Test
    void constructorIsPrivate() throws Exception {
        var ctor = DataManager.class.getDeclaredConstructors()[0];
        assertTrue(java.lang.reflect.Modifier.isPrivate(ctor.getModifiers()));
    }

    @Test
    void dataDirectoryCanBeConfiguredFromTheSystemProperty() {
        String configured = System.getProperty("studycafe.data.dir");
        Path expected = Path.of(configured == null ? "data" : configured).toAbsolutePath().normalize();
        assertEquals(expected, DataManager.getInstance().dataDir());
    }
}
