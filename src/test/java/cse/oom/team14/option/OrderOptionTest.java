package cse.oom.team14.option;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderOptionTest {
    @Test
    void optionDecoratorsAddTheirOwnPrices() {
        UsagePrice price = OptionPricing.decorate(7_000, "라떼 2잔",
                EnumSet.of(OrderOption.MONITOR, OrderOption.UNLIMITED_DRINK));

        assertEquals(10_000, price.priceWon());
        assertTrue(price.description().contains("라떼 2잔"));
        assertTrue(price.description().contains("모니터"));
        assertTrue(price.description().contains("음료 무제한"));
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
        assertEquals(7_000, OptionPricing.price(7_000, null));
        assertEquals(7_000, OptionPricing.price(7_000, EnumSet.noneOf(OrderOption.class)));
        assertEquals(0, OptionPricing.price(0, null));
    }
}
