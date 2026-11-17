package cse.oom.team14.common;

import java.lang.reflect.Modifier;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CafeConfigTest {
    @Test
    void isASingleImmutableConfiguration() {
        CafeConfig config = CafeConfig.getInstance();

        assertSame(config, CafeConfig.getInstance());
        assertTrue(Modifier.isPrivate(CafeConfig.class.getDeclaredConstructors()[0].getModifiers()));
        assertTrue(config.dataDir().isAbsolute());
        assertTrue(config.lowStockThreshold() >= 0);
        assertFalse(config.cafeName().isBlank());
        assertEquals(config.initialStock(), Map.copyOf(config.initialStock()));
        assertThrows(UnsupportedOperationException.class, () -> config.initialStock().put(null, 1));
    }
}
