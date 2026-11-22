package cse.oom.team14.common;

import cse.oom.team14.order.model.Drink;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CafeConfigTest {
    @Test
    void loadsTheStandardPresetByDefault() {
        CafeConfig config = CafeConfig.load(key -> null);

        assertTrue(config.dataDir().isAbsolute());
        assertTrue(config.lowStockThreshold() >= 0);
        assertFalse(config.cafeName().isBlank());
        assertEquals(config.initialStock(), Map.copyOf(config.initialStock()));
        assertThrows(UnsupportedOperationException.class, () -> config.initialStock().put(null, 1));
        assertEquals("standard", config.setupName());
        assertEquals(46, config.seatLayout().build().size());
        assertEquals(3_000, config.priceList().singleUsePrice(2));
        assertEquals(3, config.discounts().size());
        assertEquals(10, config.initialStock().get(Drink.WATER));
    }

    @Test
    void loadsTheExamPresetAndAppliesSystemStockOverrides() {
        Map<String, String> properties = Map.of(
                "studycafe.setup", "exam",
                "studycafe.stock.initial", "5");
        CafeConfig config = CafeConfig.load(properties::get);

        assertEquals("exam", config.setupName());
        assertEquals(48, config.seatLayout().build().size());
        assertEquals(2_500, config.priceList().singleUsePrice(2));
        assertEquals(3, config.discounts().size());
        assertEquals(5, config.initialStock().get(Drink.AMERICANO));
        assertEquals(5, config.initialStock().get(Drink.WATER));
    }

    @Test
    void rejectsUnknownSetup() {
        assertThrows(IllegalArgumentException.class,
                () -> CafeConfig.load(key -> key.equals("studycafe.setup") ? "unknown" : null));
    }
}
