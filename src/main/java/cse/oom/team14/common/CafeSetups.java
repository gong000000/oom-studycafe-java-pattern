package cse.oom.team14.common;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.DiscountPolicy;
import cse.oom.team14.pricing.HappyHourDiscountPolicy;
import cse.oom.team14.pricing.NightDiscountPolicy;
import cse.oom.team14.pricing.PriceList;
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

/** standard·exam 프리셋과 공통 할인·재고 구성을 제공한다. */
public final class CafeSetups {
    private static final Map<String, CafeSetupCreator> PRESETS = Map.of(
            "standard", new StandardCreator(),
            "exam", new ExamCreator());

    private CafeSetups() { }

    public static CafeSetup of(String name, ZoneId zone) {
        String key = name == null || name.isBlank() ? "standard" : name.trim().toLowerCase(Locale.ROOT);
        CafeSetupCreator creator = PRESETS.get(key);
        if (creator == null) {
            throw new IllegalArgumentException("studycafe.setup 설정은 "
                    + String.join(", ", PRESETS.keySet()) + " 중 하나여야 합니다: " + name);
        }
        return creator.create(zone);
    }

    public static CafeSetup standard(ZoneId zone) {
        return new StandardCreator().create(zone);
    }

    public static CafeSetup exam(ZoneId zone) {
        return new ExamCreator().create(zone);
    }

    static Map<Drink, Integer> stock(int quantity) {
        Map<Drink, Integer> stock = new EnumMap<>(Drink.class);
        for (Drink drink : Drink.values()) stock.put(drink, quantity);
        return stock;
    }

    static List<DiscountPolicy> discounts(ZoneId zone) {
        return List.of(
                new NightDiscountPolicy(zone, LocalTime.of(22, 0), LocalTime.of(6, 0), 20),
                new WeekendDiscountPolicy(zone, 10),
                new WeekdayOnlyDiscountDecorator(zone,
                        new HappyHourDiscountPolicy(zone, LocalTime.of(14, 0), LocalTime.of(17, 0), 15)));
    }

    private static final class StandardCreator extends CafeSetupCreator {
        @Override protected String name() { return "standard"; }
        @Override protected SeatLayout createSeatLayout() { return SeatLayout.standard(); }
        @Override protected PriceList createPriceList() { return StandardPriceList.standard(); }
    }

    private static final class ExamCreator extends CafeSetupCreator {
        @Override protected String name() { return "exam"; }
        @Override protected SeatLayout createSeatLayout() { return SeatLayout.exam(); }
        @Override protected PriceList createPriceList() { return StandardPriceList.exam(); }
    }
}
