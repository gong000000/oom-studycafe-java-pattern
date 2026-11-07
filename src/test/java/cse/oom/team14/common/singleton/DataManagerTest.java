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
