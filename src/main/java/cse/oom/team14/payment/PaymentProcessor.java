package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

public interface PaymentProcessor {
    PaymentMethod method();

    void pay(Member member, PaymentRequest request);

    void refund(Member member, long amountWon);

    default void restore(Member member, long amountWon) {
        pay(member, new PaymentRequest(amountWon, 0));
    }
}
