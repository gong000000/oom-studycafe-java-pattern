package cse.oom.team14.order.model;

import cse.oom.team14.core.state.Restorable;
import java.util.EnumMap;
import java.util.Map;

/** 음료 재고를 조회·차감·복원한다. */
public final class Inventory implements Restorable<Map<Drink, Integer>> {
    private final EnumMap<Drink, Integer> stock = new EnumMap<>(Drink.class);

    public Inventory(Map<Drink, Integer> initial) {
        restore(initial == null ? Map.of() : initial);
    }

    @Override
    public Map<Drink, Integer> snapshot() {
        return Map.copyOf(stock);
    }

    public int quantity(Drink drink) {
        if (drink == null) throw new IllegalArgumentException("drink must not be null");
        return stock.getOrDefault(drink, 0);
    }

    public void take(Drink drink, int quantity) {
        if (drink == null) throw new IllegalArgumentException("drink must not be null");
        if (quantity <= 0) throw new IllegalArgumentException("차감 수량은 1 이상이어야 합니다.");
        int remaining = quantity(drink) - quantity;
        if (remaining < 0) throw new IllegalStateException(drink.getLabel() + " 재고가 부족합니다.");
        stock.put(drink, remaining);
    }

    public void add(Drink drink, int quantity) {
        if (drink == null) throw new IllegalArgumentException("drink must not be null");
        if (quantity <= 0) throw new IllegalArgumentException("복원 수량은 1 이상이어야 합니다.");
        stock.merge(drink, quantity, Math::addExact);
    }

    @Override
    public void restore(Map<Drink, Integer> next) {
        if (next == null) throw new IllegalArgumentException("stock must not be null");
        EnumMap<Drink, Integer> copy = new EnumMap<>(Drink.class);
        for (Map.Entry<Drink, Integer> entry : next.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() < 0) {
                throw new IllegalArgumentException("재고는 0 이상의 값이어야 합니다.");
            }
            copy.put(entry.getKey(), entry.getValue());
        }
        stock.clear();
        stock.putAll(copy);
    }
}
