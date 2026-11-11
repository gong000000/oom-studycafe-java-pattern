package cse.oom.team14.pricing;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PricingCatalogTest {
    @Test
    void listsAllSingleUseTicketsAtTheirPostedPrices() {
        assertEquals(List.of(
                new PricingCatalog.SingleUseOffer(2, 3_000),
                new PricingCatalog.SingleUseOffer(3, 4_000),
                new PricingCatalog.SingleUseOffer(4, 5_000),
                new PricingCatalog.SingleUseOffer(6, 6_000),
                new PricingCatalog.SingleUseOffer(9, 8_000),
                new PricingCatalog.SingleUseOffer(12, 10_000)
        ), PricingCatalog.singleUseOffers());
    }

    @Test
    void looksUpOnlyAnExactSingleUseTicket() {
        assertEquals(5_000, PricingCatalog.singleUseOffer(4).priceWon());
        assertThrows(IllegalArgumentException.class, () -> PricingCatalog.singleUseOffer(5));
    }

    @Test
    void listsAllPeriodPricesAndLockerBenefits() {
        assertEquals(List.of(
                new PricingCatalog.PeriodOffer(1, 0, 45_000, 54_000, false),
                new PricingCatalog.PeriodOffer(2, 0, 76_500, 93_500, false),
                new PricingCatalog.PeriodOffer(3, 0, 104_000, 128_000, false),
                new PricingCatalog.PeriodOffer(4, 3, 120_000, 150_000, false),
                new PricingCatalog.PeriodOffer(6, 6, 182_000, 210_000, true),
                new PricingCatalog.PeriodOffer(8, 10, 227_500, 260_000, true),
                new PricingCatalog.PeriodOffer(12, 14, 330_000, 360_000, true)
        ), PricingCatalog.periodOffers());
    }

    @Test
    void includesBonusDaysInThePeriodEntitlement() {
        assertEquals(List.of(7, 14, 21, 31, 48, 66, 98),
                PricingCatalog.periodOffers().stream().map(PricingCatalog.PeriodOffer::totalDays).toList());
    }

    @Test
    void listsAllTimeCreditPricesAndBonusHours() {
        assertEquals(List.of(
                new PricingCatalog.TimeCreditOffer(50, 0, 60_000),
                new PricingCatalog.TimeCreditOffer(100, 10, 110_000),
                new PricingCatalog.TimeCreditOffer(150, 20, 160_000),
                new PricingCatalog.TimeCreditOffer(200, 30, 200_000)
        ), PricingCatalog.timeCreditOffers());
    }

    @Test
    void includesBonusHoursInTheTimeCreditEntitlement() {
        assertEquals(List.of(50, 110, 170, 230),
                PricingCatalog.timeCreditOffers().stream().map(PricingCatalog.TimeCreditOffer::totalHours).toList());
    }

    @Test
    void listsLockerAsASeparateOffer() {
        assertEquals(new PricingCatalog.LockerOffer(4, 10_000), PricingCatalog.lockerOffer());
    }
}
