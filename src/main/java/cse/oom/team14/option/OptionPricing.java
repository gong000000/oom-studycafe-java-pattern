package cse.oom.team14.option;

import java.util.Set;

public final class OptionPricing {
    private OptionPricing() { }

    public static UsagePrice decorate(long basePriceWon, String description, Set<OrderOption> options) {
        UsagePrice price = new BaseUsagePrice(basePriceWon, description);
        Set<OrderOption> selected = options == null ? Set.of() : options;
        for (OrderOption option : OrderOption.values()) {
            if (!selected.contains(option)) continue;
            price = option.decorate(price);
        }
        return price;
    }

    public static long price(long basePriceWon, Set<OrderOption> options) {
        return decorate(basePriceWon, "기본 이용", options).priceWon();
    }
}
