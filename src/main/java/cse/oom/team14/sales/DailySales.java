package cse.oom.team14.sales;

import java.time.LocalDate;

/** 일별 매출·환불·예약·이용률을 표현한다. */
public record DailySales(LocalDate date, int paymentCount, long revenueWon, long refundWon,
                         long netRevenueWon, int reservationCount, double utilizationPercent) {
    public DailySales {
        if (date == null) throw new IllegalArgumentException("날짜가 필요합니다.");
        if (paymentCount < 0 || reservationCount < 0) {
            throw new IllegalArgumentException("건수는 음수일 수 없습니다.");
        }
        if (revenueWon < 0 || refundWon < 0) {
            throw new IllegalArgumentException("매출과 환불 금액은 음수일 수 없습니다.");
        }
        if (utilizationPercent < 0 || utilizationPercent > 100) {
            throw new IllegalArgumentException("좌석 이용률은 0~100 사이여야 합니다.");
        }
    }
}
