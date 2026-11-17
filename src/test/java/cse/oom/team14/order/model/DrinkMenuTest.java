package cse.oom.team14.order.model;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DrinkMenuTest {
    @Test
    void menuCoversEveryCategoryWithDisplayLabels() {
        assertEquals(10, Drink.values().length);
        assertEquals(4, DrinkCategory.values().length);
        for (Drink drink : Drink.values()) {
            assertTrue(drink.getPrice() > 0);
            assertTrue(drink.getMenuLabel().startsWith(drink.getCategory().label() + " · "));
        }
        assertEquals(DrinkCategory.COFFEE, Drink.AMERICANO.getCategory());
        assertEquals(DrinkCategory.TEA, Drink.CHAMOMILE.getCategory());
        assertEquals(DrinkCategory.ADE, Drink.GRAPEFRUIT_ADE.getCategory());
        assertEquals(DrinkCategory.BOTTLE, Drink.WATER.getCategory());
        assertTrue(Arrays.stream(Drink.values()).allMatch(drink -> drink.getPrice() >= 1_000));
    }
}
