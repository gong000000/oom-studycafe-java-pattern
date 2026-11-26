package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

/** 카드 결제·환불·복원을 처리한다. */
public final class CardPaymentProcessor extends AmountCheckedProcessor {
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

    @Override
    public void restore(Member member, long amountWon) {
        requireAmount(amountWon);
    }
}
