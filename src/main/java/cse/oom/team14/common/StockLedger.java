package cse.oom.team14.common;

import cse.oom.team14.notification.Notification;
import cse.oom.team14.notification.NotificationType;
import cse.oom.team14.notification.Recipient;
import cse.oom.team14.order.model.Drink;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class StockLedger {
    private final int threshold;

    public StockLedger(int threshold) {
        if (threshold < 0) throw new IllegalArgumentException("재고 기준치는 음수일 수 없습니다.");
        this.threshold = threshold;
    }

    public void lowStock(Map<Drink, Integer> before, Map<Drink, Integer> after,
                         Instant now, Consumer<Notification> lowStock) {
        for (Drink drink : Drink.values()) {
            int previous = before.getOrDefault(drink, 0);
            int current = after.getOrDefault(drink, 0);
            if (current >= previous || current > threshold) continue;
            lowStock.accept(new Notification(
                    NotificationType.LOW_STOCK + ":" + UUID.randomUUID(),
                    NotificationType.LOW_STOCK, Recipient.Admin.INSTANCE, now,
                    "재고 부족 · " + drink.getLabel() + " " + current + "개 (기준 " + threshold + "개)"));
        }
    }
}
