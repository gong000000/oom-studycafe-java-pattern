package cse.oom.team14.order.command;

import cse.oom.team14.common.command.SnapshotCommand;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import java.util.EnumMap;
import java.util.Map;

public final class AdjustStockCommand extends SnapshotCommand<Map<Drink, Integer>> {
    private final Inventory inventory;
    private final Drink drink;
    private final int quantity;

    public AdjustStockCommand(Inventory inventory, Drink drink, int quantity) {
        super("재고 변경");
        if (inventory == null) throw new IllegalArgumentException("inventory must not be null");
        if (drink == null) throw new IllegalArgumentException("drink must not be null");
        if (quantity < 0) throw new IllegalArgumentException("재고는 0 이상이어야 합니다.");
        this.inventory = inventory;
        this.drink = drink;
        this.quantity = quantity;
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
        inventory.replace(next);
    }

    @Override
    protected void restoreState(Map<Drink, Integer> state) {
        inventory.replace(state);
    }

    @Override
    protected String subject() {
        return "재고";
    }

    @Override
    public String getDescription() {
        return "재고 — " + drink.getLabel() + " " + quantity + "개";
    }
}
