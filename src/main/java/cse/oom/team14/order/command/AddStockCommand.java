package cse.oom.team14.order.command;

import cse.oom.team14.core.command.AbstractCommand;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;

/** 재고 추가와 Undo 차감을 처리한다. */
public final class AddStockCommand extends AbstractCommand {
    private final Inventory inventory;
    private final Drink drink;
    private final int quantity;

    public AddStockCommand(Inventory inventory, Drink drink, int quantity) {
        if (inventory == null) throw new IllegalArgumentException("inventory must not be null");
        if (drink == null) throw new IllegalArgumentException("drink must not be null");
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
        this.inventory = inventory;
        this.drink = drink;
        this.quantity = quantity;
    }

    @Override protected void doExecute() { inventory.add(drink, quantity); }
    @Override protected void doUndo() { inventory.take(drink, quantity); }

    @Override
    public String getDescription() {
        return "재고 추가 — " + drink.getLabel() + " " + quantity + "개";
    }
}
