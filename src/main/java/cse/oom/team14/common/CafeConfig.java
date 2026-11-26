package cse.oom.team14.common;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.DiscountPolicy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.seat.model.SeatLayout;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/** 시스템 프로퍼티와 환경 변수에서 운영 설정을 읽는다. */
public final class CafeConfig {
    private final Path dataDir;
    private final Map<Drink, Integer> initialStock;
    private final int lowStockThreshold;
    private final CafeSetup setup;
    private final ZoneId zone;
    private final String cafeName;

    private CafeConfig(Path dataDir, Map<Drink, Integer> initialStock, int lowStockThreshold,
                       CafeSetup setup, ZoneId zone, String cafeName) {
        this.dataDir = dataDir;
        this.initialStock = Map.copyOf(initialStock);
        this.lowStockThreshold = lowStockThreshold;
        this.setup = setup;
        this.zone = zone;
        this.cafeName = cafeName;
    }

    public static CafeConfig load(UnaryOperator<String> properties) {
        if (properties == null) throw new IllegalArgumentException("설정 소스가 필요합니다.");
        Path dataDir = Path.of(setting(properties, "studycafe.data.dir", "data"))
                .toAbsolutePath().normalize();
        int threshold = nonNegativeSetting(properties, "studycafe.stock.threshold", 2);
        ZoneId zone = ZoneId.of(setting(properties, "studycafe.zone", "Asia/Seoul"));
        CafeSetup setup = CafeSetups.of(properties.apply("studycafe.setup"), zone);
        String configuredName = properties.apply("studycafe.name");
        String cafeName = configuredName == null || configuredName.isBlank()
                ? "OOM 스터디카페" : configuredName.trim();
        return new CafeConfig(dataDir, readInitialStock(properties, setup.initialStock()),
                threshold, setup, zone, cafeName);
    }

    public Path dataDir() { return dataDir; }
    public Map<Drink, Integer> initialStock() { return Map.copyOf(initialStock); }
    public int lowStockThreshold() { return lowStockThreshold; }
    public SeatLayout seatLayout() { return setup.seatLayout(); }
    public PriceList priceList() { return setup.priceList(); }
    public List<DiscountPolicy> discounts() { return setup.discounts(); }
    public ZoneId zone() { return zone; }
    public String cafeName() { return cafeName; }
    public String setupName() { return setup.name(); }

    private static Map<Drink, Integer> readInitialStock(UnaryOperator<String> properties,
            Map<Drink, Integer> base) {
        Map<Drink, Integer> initial = new EnumMap<>(Drink.class);
        if (base != null) initial.putAll(base);
        int common = integerSetting(properties, "studycafe.stock.initial", -1);
        for (Drink drink : Drink.values()) {
            int quantity = integerSetting(properties, "studycafe.stock." + drink.name(), common);
            if (quantity >= 0) initial.put(drink, quantity);
        }
        return initial;
    }

    private static int nonNegativeSetting(UnaryOperator<String> properties, String key, int fallback) {
        int value = integerSetting(properties, key, fallback);
        if (value < 0) throw new IllegalArgumentException(key + " 설정은 0 이상의 정수여야 합니다.");
        return value;
    }

    private static int integerSetting(UnaryOperator<String> properties, String key, int fallback) {
        String value = properties.apply(key);
        if (value == null) return fallback;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(key + " 설정은 정수여야 합니다.", ex);
        }
    }

    private static String setting(UnaryOperator<String> properties, String key, String fallback) {
        String value = properties.apply(key);
        return value == null || value.isBlank() ? fallback : value;
    }
}
