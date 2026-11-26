package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

/** 포인트 결제·환불·복원을 처리한다. */
public final class PointPaymentProcessor implements PaymentProcessor {
    @Override
    public PaymentMethod method() {
        return PaymentMethod.POINT;
    }

    @Override
    public void pay(Member member, PaymentRequest request) {
        if (request == null) throw new IllegalArgumentException("결제 요청이 필요합니다.");
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        member.deductPointsWon(request.amountWon());
    }

    @Override
    public void refund(Member member, long amountWon) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        member.addPointsWon(amountWon);
    }

    @Override
    public void restore(Member member, long amountWon) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        member.deductPointsWon(amountWon);
    }
}
