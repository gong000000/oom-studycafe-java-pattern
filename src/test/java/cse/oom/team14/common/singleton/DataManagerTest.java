package cse.oom.team14.common.singleton;

import cse.oom.team14.common.DataStore;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataManagerTest {
    @Test
    void testGetInstanceSame() {
        DataManager a = DataManager.getInstance();
        DataManager b = DataManager.getInstance();
        assertSame(a, b);
    }

    @Test
    void testDataManagerIsADataStore() {
        assertTrue(DataManager.getInstance() instanceof DataStore);
    }

    @Test
    void testGetInstanceSameAcrossThreads() throws Exception {
        int n = 32;
        DataManager[] results = new DataManager[n];
        Thread[] threads = new Thread[n];
        for (int i = 0; i < n; i++) {
            final int idx = i;
            threads[i] = new Thread(() -> results[idx] = DataManager.getInstance());
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
        for (DataManager r : results) assertSame(results[0], r);
    }

    @Test
    void testConstructorIsPrivate() throws Exception {
        var ctor = DataManager.class.getDeclaredConstructors()[0];
        assertTrue(java.lang.reflect.Modifier.isPrivate(ctor.getModifiers()));
    }

    @Test
    void theDataDirectoryIsFixedInsteadOfTakenFromASystemProperty() {
        assertEquals("data", DataManager.getInstance().dataDir().toString());
    }
}
