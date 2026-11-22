package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

public final class CashPaymentProcessor implements PaymentProcessor {
    @Override
    public PaymentMethod method() {
        return PaymentMethod.CASH;
    }

    @Override
    public void pay(Member member, long amountWon) {
        requireAmount(amountWon);
    }

    @Override
    public void refund(Member member, long amountWon) {
        requireAmount(amountWon);
    }

    private static void requireAmount(long amountWon) {
        if (amountWon <= 0) throw new IllegalArgumentException("결제 금액은 1원 이상이어야 합니다.");
    }
}
