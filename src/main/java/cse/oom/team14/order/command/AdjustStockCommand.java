package cse.oom.team14.order.command;

import cse.oom.team14.core.command.SnapshotCommand;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import java.util.EnumMap;
import java.util.Map;

/** 재고 수량을 지정 값으로 변경한다. */
public final class AdjustStockCommand extends SnapshotCommand<Map<Drink, Integer>> {
    private final Inventory inventory;
    private final Drink drink;
    private final int quantity;

    public AdjustStockCommand(Inventory inventory, Drink drink, int quantity) {
        super(label(drink, quantity));
        if (inventory == null) throw new IllegalArgumentException("inventory must not be null");
        if (quantity < 0) throw new IllegalArgumentException("재고는 0 이상이어야 합니다.");
        this.inventory = inventory;
        this.drink = drink;
        this.quantity = quantity;
    }

    private static String label(Drink drink, int quantity) {
        if (drink == null) throw new IllegalArgumentException("drink must not be null");
        return drink.getLabel() + " " + quantity + "개 재고 변경";
    }

    @Override
    protected Map<Drink, Integer> currentState() {
        return inventory.snapshot();
    }

    @Override
    protected void perform() {
        Map<Drink, Integer> next = new EnumMap<>(Drink.class);
        next.putAll(inventory.snapshot());
        next.put(drink, quantity);
        inventory.restore(next);
    }

    @Override
    protected void restoreState(Map<Drink, Integer> state) {
        inventory.restore(state);
    }

    @Override
    protected String subject() {
        return "재고";
    }
}
