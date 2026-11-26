package cse.oom.team14.sales;

import cse.oom.team14.order.model.Drink;

/** 음료별 판매량과 매출을 표현한다. */
public record DrinkSales(Drink drink, int quantity, long revenueWon) {
    public DrinkSales {
        if (drink == null) throw new IllegalArgumentException("음료가 필요합니다.");
        if (quantity < 0) throw new IllegalArgumentException("판매 수량은 음수일 수 없습니다.");
        if (revenueWon < 0) throw new IllegalArgumentException("매출은 음수일 수 없습니다.");
    }
}
