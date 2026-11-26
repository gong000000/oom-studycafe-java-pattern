package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

/** 결제 수단별 결제·환불·복원 전략 계약이다. */
public interface PaymentProcessor {
    PaymentMethod method();

    void pay(Member member, PaymentRequest request);

    void refund(Member member, long amountWon);

    void restore(Member member, long amountWon);
}
