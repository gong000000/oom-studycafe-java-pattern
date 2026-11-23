package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

public final class CashPaymentProcessor implements PaymentProcessor {
    @Override
    public PaymentMethod method() {
        return PaymentMethod.CASH;
    }

    @Override
    public void pay(Member member, PaymentRequest request) {
        if (request == null) throw new IllegalArgumentException("결제 요청이 필요합니다.");
        requireAmount(request.amountWon());
        if (request.cashReceivedWon() < request.amountWon()) {
            throw new IllegalStateException("받은 현금이 결제 금액보다 부족합니다.");
        }
    }

    @Override
    public void refund(Member member, long amountWon) {
        requireAmount(amountWon);
    }

    @Override
    public void restore(Member member, long amountWon) {
        requireAmount(amountWon);
    }

    private static void requireAmount(long amountWon) {
        if (amountWon <= 0) throw new IllegalArgumentException("결제 금액은 1원 이상이어야 합니다.");
    }
}
