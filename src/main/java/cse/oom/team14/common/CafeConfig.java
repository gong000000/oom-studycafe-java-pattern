package cse.oom.team14.common;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.seat.model.SeatLayout;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.Map;

public final class CafeConfig {
    private static final class Holder {
        static final CafeConfig INSTANCE = new CafeConfig();
    }

    private final Path dataDir;
    private final Map<Drink, Integer> initialStock;
    private final int lowStockThreshold;
    private final SeatLayout seatLayout;
    private final ZoneId zone;
    private final String cafeName;

    private CafeConfig() {
        this.dataDir = Path.of(System.getProperty("studycafe.data.dir", "data"))
                .toAbsolutePath().normalize();
        this.lowStockThreshold = nonNegativeSetting("studycafe.stock.threshold", 2);
        this.initialStock = readInitialStock();
        this.seatLayout = SeatLayout.standard();
        this.zone = ZoneId.of(System.getProperty("studycafe.zone", "Asia/Seoul"));
        String configuredName = System.getProperty("studycafe.name");
        this.cafeName = configuredName == null || configuredName.isBlank()
                ? "OOM 스터디카페" : configuredName.trim();
    }

    public static CafeConfig getInstance() {
        return Holder.INSTANCE;
    }

    public Path dataDir() { return dataDir; }
    public Map<Drink, Integer> initialStock() { return Map.copyOf(initialStock); }
    public int lowStockThreshold() { return lowStockThreshold; }
    public SeatLayout seatLayout() { return seatLayout; }
    public ZoneId zone() { return zone; }
    public String cafeName() { return cafeName; }

    private static Map<Drink, Integer> readInitialStock() {
        int common = integerSetting("studycafe.stock.initial", -1);
        Map<Drink, Integer> initial = new EnumMap<>(Drink.class);
        for (Drink drink : Drink.values()) {
            int quantity = integerSetting("studycafe.stock." + drink.name(), common);
            if (quantity >= 0) initial.put(drink, quantity);
        }
        return Map.copyOf(initial);
    }

    private static int nonNegativeSetting(String key, int fallback) {
        int value = integerSetting(key, fallback);
        if (value < 0) throw new IllegalArgumentException(key + " 설정은 0 이상의 정수여야 합니다.");
        return value;
    }

    private static int integerSetting(String key, int fallback) {
        String value = System.getProperty(key);
        if (value == null) return fallback;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(key + " 설정은 정수여야 합니다.", ex);
        }
    }
}
