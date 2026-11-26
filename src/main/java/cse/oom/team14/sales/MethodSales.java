package cse.oom.team14.sales;

import cse.oom.team14.payment.PaymentMethod;

/** 결제 수단별 매출과 환불을 표현한다. */
public record MethodSales(PaymentMethod method, int paymentCount, long revenueWon, long refundWon,
                          long netRevenueWon) {
    public MethodSales {
        if (method == null) throw new IllegalArgumentException("결제 수단이 필요합니다.");
        if (paymentCount < 0) throw new IllegalArgumentException("결제 건수는 음수일 수 없습니다.");
        if (revenueWon < 0 || refundWon < 0) {
            throw new IllegalArgumentException("매출과 환불 금액은 음수일 수 없습니다.");
        }
    }
}
