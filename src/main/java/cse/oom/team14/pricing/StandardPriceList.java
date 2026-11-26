package cse.oom.team14.pricing;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** standard·exam 가격표를 제공한다. */
public final class StandardPriceList implements PriceList {
    private final Map<Integer, Long> singleUse;
    private final Map<Integer, Long> periodPass;

    public StandardPriceList(Map<Integer, Long> singleUse, Map<Integer, Long> periodPass) {
        if (singleUse == null || periodPass == null) throw new IllegalArgumentException("가격표가 필요합니다.");
        this.singleUse = new LinkedHashMap<>(singleUse);
        this.periodPass = new LinkedHashMap<>(periodPass);
    }

    public static StandardPriceList standard() {
        Map<Integer, Long> hourly = new LinkedHashMap<>();
        hourly.put(2, 3_000L);
        hourly.put(3, 4_000L);
        hourly.put(4, 5_000L);
        hourly.put(6, 6_000L);
        hourly.put(9, 8_000L);
        hourly.put(12, 10_000L);
        Map<Integer, Long> weekly = new LinkedHashMap<>();
        weekly.put(4, 120_000L);
        weekly.put(8, 227_500L);
        weekly.put(12, 330_000L);
        return new StandardPriceList(hourly, weekly);
    }

    public static StandardPriceList exam() {
        Map<Integer, Long> hourly = new LinkedHashMap<>();
        hourly.put(2, 2_500L);
        hourly.put(3, 3_500L);
        hourly.put(4, 4_500L);
        hourly.put(6, 5_500L);
        hourly.put(9, 7_500L);
        hourly.put(12, 9_000L);
        Map<Integer, Long> weekly = new LinkedHashMap<>();
        weekly.put(4, 100_000L);
        weekly.put(8, 190_000L);
        weekly.put(12, 270_000L);
        return new StandardPriceList(hourly, weekly);
    }

    @Override public List<Integer> singleUseHours() { return List.copyOf(singleUse.keySet()); }
    @Override public List<Integer> periodPassWeeks() { return List.copyOf(periodPass.keySet()); }

    @Override
    public long singleUsePrice(int hours) {
        Long price = singleUse.get(hours);
        if (price == null) throw new IllegalArgumentException("등록되지 않은 1회 이용권입니다: " + hours);
        return price;
    }

    @Override
    public long periodPassPrice(int weeks) {
        Long price = periodPass.get(weeks);
        if (price == null) throw new IllegalArgumentException("등록되지 않은 기간이용권입니다: " + weeks);
        return price;
    }
}
