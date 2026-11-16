package cse.oom.team14.common;

import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationType;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockLedgerTest {
    private static final Instant NOW = Instant.parse("2026-11-16T01:00:00Z");

    @Test
    void reportsLowStockWhenStockDecreasesToTheThreshold() {
        StockLedger ledger = new StockLedger(2);
        Inventory inventory = new Inventory(Map.of(Drink.LATTE, 5));
        List<Notification> notices = new ArrayList<>();

        inventory.take(Drink.LATTE, 3);
        ledger.lowStock(Map.of(Drink.LATTE, 5), inventory.snapshot(), NOW, notices::add);

        assertEquals(1, notices.size());
        assertEquals(NotificationType.LOW_STOCK, notices.get(0).type());
        assertTrue(notices.get(0).message().contains("2개"));
    }

    @Test
    void doesNotReportWhenStockIncreases() {
        StockLedger ledger = new StockLedger(2);
        Inventory inventory = new Inventory(Map.of(Drink.LATTE, 1));
        List<Notification> notices = new ArrayList<>();

        inventory.add(Drink.LATTE, 2);
        ledger.lowStock(Map.of(Drink.LATTE, 1), inventory.snapshot(), NOW, notices::add);

        assertTrue(notices.isEmpty());
    }

    @Test
    void inventoryRejectsInsufficientStock() {
        Inventory inventory = new Inventory(Map.of(Drink.LATTE, 2));

        assertThrows(IllegalStateException.class, () -> inventory.take(Drink.LATTE, 3));
        assertEquals(2, inventory.quantity(Drink.LATTE));
    }

    @Test
    void negativeThresholdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new StockLedger(-1));
    }
}
