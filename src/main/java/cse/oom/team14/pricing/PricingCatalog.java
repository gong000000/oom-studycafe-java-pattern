package cse.oom.team14.pricing;

import java.util.List;

/** Selling prices and benefits from the M.I.T study cafe rate card. */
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
            new PeriodOffer(1, 0, 45_000, 54_000, false),
            new PeriodOffer(2, 0, 76_500, 93_500, false),
            new PeriodOffer(3, 0, 104_000, 128_000, false),
            new PeriodOffer(4, 3, 120_000, 150_000, false),
            new PeriodOffer(6, 6, 182_000, 210_000, true),
            new PeriodOffer(8, 10, 227_500, 260_000, true),
            new PeriodOffer(12, 14, 330_000, 360_000, true)
    );
    private static final List<TimeCreditOffer> TIME_CREDIT_OFFERS = List.of(
            new TimeCreditOffer(50, 0, 60_000),
            new TimeCreditOffer(100, 10, 110_000),
            new TimeCreditOffer(150, 20, 160_000),
            new TimeCreditOffer(200, 30, 200_000)
    );
    private static final LockerOffer LOCKER_OFFER = new LockerOffer(4, 10_000);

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

    public static List<TimeCreditOffer> timeCreditOffers() {
        return TIME_CREDIT_OFFERS;
    }

    public static LockerOffer lockerOffer() {
        return LOCKER_OFFER;
    }

    public record SingleUseOffer(int hours, long priceWon) {
    }

    public record PeriodOffer(int weeks, int bonusDays, long freeSeatPriceWon,
            long fixedSeatPriceWon, boolean includesLocker) {
        public int totalDays() {
            return weeks * 7 + bonusDays;
        }
    }

    public record TimeCreditOffer(int hours, int bonusHours, long priceWon) {
        public int totalHours() {
            return hours + bonusHours;
        }
    }

    public record LockerOffer(int weeks, long priceWon) {
    }
}
