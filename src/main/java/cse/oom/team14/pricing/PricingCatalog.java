package cse.oom.team14.pricing;

import java.util.List;

public final class PricingCatalog {
    private static final List<SingleUseOffer> SINGLE_USE_OFFERS = List.of(
            new SingleUseOffer(2, 3_000),
            new SingleUseOffer(3, 4_000),
            new SingleUseOffer(4, 5_000),
            new SingleUseOffer(6, 6_000),
            new SingleUseOffer(9, 8_000),
            new SingleUseOffer(12, 10_000)
    );
    private static final List<PeriodOffer> PERIOD_OFFERS = List.of(
            new PeriodOffer(4, 120_000),
            new PeriodOffer(8, 227_500),
            new PeriodOffer(12, 330_000)
    );

    private PricingCatalog() {
    }

    public static List<SingleUseOffer> singleUseOffers() {
        return SINGLE_USE_OFFERS;
    }

    public static SingleUseOffer singleUseOffer(int hours) {
        return SINGLE_USE_OFFERS.stream()
                .filter(offer -> offer.hours() == hours)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 1회 이용권입니다: " + hours));
    }

    public static List<PeriodOffer> periodOffers() {
        return PERIOD_OFFERS;
    }

    public static PeriodOffer periodOffer(int weeks) {
        return PERIOD_OFFERS.stream()
                .filter(offer -> offer.weeks() == weeks)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 기간이용권입니다: " + weeks));
    }

    public record SingleUseOffer(int hours, long priceWon) {
    }

    public record PeriodOffer(int weeks, long priceWon) {
    }
}
