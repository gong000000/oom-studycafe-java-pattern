package cse.oom.team14.common;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.DiscountPolicy;
import cse.oom.team14.pricing.HappyHourDiscountPolicy;
import cse.oom.team14.pricing.NightDiscountPolicy;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.WeekdayOnlyDiscountDecorator;
import cse.oom.team14.pricing.WeekendDiscountPolicy;
import cse.oom.team14.seat.model.SeatLayout;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public final class CafeSetups {
    private static final Map<String, Function<ZoneId, CafeSetup>> PRESETS = Map.of(
            "standard", CafeSetups::standard,
            "exam", CafeSetups::exam);

    private CafeSetups() { }

    public static CafeSetup of(String name, ZoneId zone) {
        String key = name == null || name.isBlank() ? "standard" : name.trim().toLowerCase(Locale.ROOT);
        Function<ZoneId, CafeSetup> preset = PRESETS.get(key);
        if (preset == null) {
            throw new IllegalArgumentException("studycafe.setup 설정은 "
                    + String.join(", ", PRESETS.keySet()) + " 중 하나여야 합니다: " + name);
        }
        return preset.apply(zone);
    }

    public static CafeSetup standard(ZoneId zone) {
        return new CafeSetup("standard", SeatLayout.standard(), StandardPriceList.standard(),
                stock(10), discounts(zone));
    }

    public static CafeSetup exam(ZoneId zone) {
        return new CafeSetup("exam", SeatLayout.exam(), StandardPriceList.exam(),
                stock(10), discounts(zone));
    }

    private static Map<Drink, Integer> stock(int quantity) {
        Map<Drink, Integer> stock = new EnumMap<>(Drink.class);
        for (Drink drink : Drink.values()) stock.put(drink, quantity);
        return stock;
    }

    private static List<DiscountPolicy> discounts(ZoneId zone) {
        return List.of(
                new NightDiscountPolicy(zone, LocalTime.of(22, 0), LocalTime.of(6, 0), 20),
                new WeekendDiscountPolicy(zone, 10),
                new WeekdayOnlyDiscountDecorator(zone,
                        new HappyHourDiscountPolicy(zone, LocalTime.of(14, 0), LocalTime.of(17, 0), 15)));
    }
}
