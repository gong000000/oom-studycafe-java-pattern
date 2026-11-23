package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

public final class CardPaymentProcessor implements PaymentProcessor {
    @Override
    public PaymentMethod method() {
        return PaymentMethod.CARD;
    }

    @Override
    public void pay(Member member, PaymentRequest request) {
        if (request == null) throw new IllegalArgumentException("결제 요청이 필요합니다.");
        requireAmount(request.amountWon());
    }

    @Override
    public void refund(Member member, long amountWon) {
        requireAmount(amountWon);
    }

    private static void requireAmount(long amountWon) {
        if (amountWon <= 0) throw new IllegalArgumentException("결제 금액은 1원 이상이어야 합니다.");
    }
}
