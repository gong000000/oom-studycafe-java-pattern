package cse.oom.team14.common;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.pricing.DiscountPolicy;
import cse.oom.team14.pricing.PriceList;
import cse.oom.team14.seat.model.SeatLayout;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 카페 이름·좌석 배치·가격표·초기 재고·할인 정책 묶음이다. */
public record CafeSetup(String name, SeatLayout seatLayout, PriceList priceList,
                        Map<Drink, Integer> initialStock, List<DiscountPolicy> discounts) {
    public CafeSetup {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("setup 이름이 필요합니다.");
        Objects.requireNonNull(seatLayout, "seatLayout");
        Objects.requireNonNull(priceList, "priceList");
        initialStock = Map.copyOf(Objects.requireNonNull(initialStock, "initialStock"));
        Objects.requireNonNull(discounts, "discounts");
        if (discounts.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("할인 정책은 null일 수 없습니다.");
        }
        discounts = List.copyOf(discounts);
    }
}
