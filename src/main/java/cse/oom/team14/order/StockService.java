package cse.oom.team14.order;

import cse.oom.team14.core.command.CommandExecutor;
import cse.oom.team14.order.command.AdjustStockCommand;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import java.util.Map;

/** 관리자 재고 변경 기능을 제공한다. */
public final class StockService {
    private final Inventory inventory;
    private final CommandExecutor commands;

    public StockService(Inventory inventory, CommandExecutor commands) {
        if (inventory == null) throw new IllegalArgumentException("재고가 필요합니다.");
        if (commands == null) throw new IllegalArgumentException("명령 실행기가 필요합니다.");
        this.inventory = inventory;
        this.commands = commands;
    }

    public void adjust(Drink drink, int quantity) {
        commands.execute(new AdjustStockCommand(inventory, drink, quantity));
    }

    public Map<Drink, Integer> stock() {
        return inventory.snapshot();
    }
}
