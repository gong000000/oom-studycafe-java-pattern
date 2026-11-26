package cse.oom.team14.sales;

import java.time.YearMonth;

/** 월별 매출과 평균 이용률을 표현한다. */
public record MonthlySales(YearMonth month, int paymentCount, long revenueWon, long refundWon,
                           long netRevenueWon, double averageUtilizationPercent) {
    public MonthlySales {
        if (month == null) throw new IllegalArgumentException("월이 필요합니다.");
        if (paymentCount < 0) throw new IllegalArgumentException("결제 건수는 음수일 수 없습니다.");
        if (revenueWon < 0 || refundWon < 0) {
            throw new IllegalArgumentException("매출과 환불 금액은 음수일 수 없습니다.");
        }
        if (averageUtilizationPercent < 0 || averageUtilizationPercent > 100) {
            throw new IllegalArgumentException("좌석 이용률은 0~100 사이여야 합니다.");
        }
    }
}
