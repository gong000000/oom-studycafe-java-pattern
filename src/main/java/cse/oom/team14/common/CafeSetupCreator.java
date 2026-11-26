package cse.oom.team14.common;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.DiscountPolicy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.seat.model.SeatLayout;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/** 프리셋별 좌석 배치와 가격표를 생성하는 Factory Method Creator다. */
public abstract class CafeSetupCreator {
    public final CafeSetup create(ZoneId zone) {
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        return new CafeSetup(name(), createSeatLayout(), createPriceList(),
                createInitialStock(), createDiscounts(zone));
    }

    protected abstract String name();

    protected abstract SeatLayout createSeatLayout();

    protected abstract PriceList createPriceList();

    protected Map<Drink, Integer> createInitialStock() {
        return CafeSetups.stock(10);
    }

    protected List<DiscountPolicy> createDiscounts(ZoneId zone) {
        return CafeSetups.discounts(zone);
    }
}
