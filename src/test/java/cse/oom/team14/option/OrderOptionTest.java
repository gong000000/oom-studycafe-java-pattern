package cse.oom.team14.option;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderOptionTest {
    @Test
    void optionFeesAreSummed() {
        long fee = EnumSet.of(OrderOption.MONITOR, OrderOption.UNLIMITED_DRINK).stream()
                .mapToLong(OrderOption::priceWon).sum();

        assertEquals(3_000, fee);
    }

    @Test
    void orderPriceIncludesSelectedOptions() {
        Order order = new Order(1, "m1", "회원", Drink.LATTE, 2,
                EnumSet.of(OrderOption.MONITOR, OrderOption.SILENT_KEYBOARD));

        assertEquals(8_500, order.getPrice());
        assertEquals(1_500, order.getOptionFeeWon());
        assertEquals(2, order.getOptions().size());
        assertEquals(7_000, new Order(2, "m1", "회원", Drink.LATTE, 2).getPrice());
    }

    @Test
    void optionFeeIsZeroForNoOptions() {
        Order plain = new Order(3, "m1", "회원", Drink.LATTE, 2, Set.of());

        assertEquals(0, plain.getOptionFeeWon());
        assertEquals(7_000, plain.getPrice());
    }
}
