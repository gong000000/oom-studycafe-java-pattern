package cse.oom.team14.sales;

import java.time.LocalDate;
import java.util.List;

/** 기간별 매출 통계 묶음이다. */
public record SalesReport(LocalDate from, LocalDate to, int paymentCount, long revenueWon,
                          long refundWon, long netRevenueWon, double averageUtilizationPercent,
                          List<DailySales> daily, List<MonthlySales> monthly,
                          List<MethodSales> methods, List<DrinkSales> drinks) {
    public SalesReport {
        if (from == null || to == null || to.isBefore(from)) {
            throw new IllegalArgumentException("조회 기간이 올바르지 않습니다.");
        }
        if (paymentCount < 0) throw new IllegalArgumentException("결제 건수는 음수일 수 없습니다.");
        if (revenueWon < 0 || refundWon < 0) {
            throw new IllegalArgumentException("매출과 환불 금액은 음수일 수 없습니다.");
        }
        if (averageUtilizationPercent < 0 || averageUtilizationPercent > 100) {
            throw new IllegalArgumentException("좌석 이용률은 0~100 사이여야 합니다.");
        }
        daily = List.copyOf(daily == null ? List.of() : daily);
        monthly = List.copyOf(monthly == null ? List.of() : monthly);
        methods = List.copyOf(methods == null ? List.of() : methods);
        drinks = List.copyOf(drinks == null ? List.of() : drinks);
    }
}
