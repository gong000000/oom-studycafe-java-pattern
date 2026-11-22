package cse.oom.team14.notification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class LowStockRule implements NotificationRule {
    private final StockLedger stockLedger;

    public LowStockRule(StockLedger stockLedger) {
        if (stockLedger == null) throw new IllegalArgumentException("재고 장부가 필요합니다.");
        this.stockLedger = stockLedger;
    }

    @Override
    public List<Notification> evaluate(NotificationContext before, NotificationContext after, Instant now) {
        List<Notification> notices = new ArrayList<>();
        stockLedger.lowStock(before.stock(), after.stock(), now, notices::add);
        return notices;
    }
}
