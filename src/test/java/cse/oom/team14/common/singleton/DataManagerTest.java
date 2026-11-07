package cse.oom.team14.common.singleton;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DataManagerTest {
    @Test
    void testGetInstanceSame() {
        DataManager a = DataManager.getInstance();
        DataManager b = DataManager.getInstance();
        assertSame(a, b);
    }

    @Test
    void testSerializeKeepsSingleton() throws Exception {
        DataManager before = DataManager.getInstance();
        byte[] bytes = serialize(before);
        DataManager after = (DataManager) deserialize(bytes);
        assertSame(before, after);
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

    private byte[] serialize(Object o) throws Exception {
        try (var baos = new ByteArrayOutputStream();
             var oos = new ObjectOutputStream(baos)) {
            oos.writeObject(o);
            return baos.toByteArray();
        }
    }

    private Object deserialize(byte[] bytes) throws Exception {
        try (var bais = new ByteArrayInputStream(bytes);
             var ois = new ObjectInputStream(bais)) {
            return ois.readObject();
        }
    }
}
