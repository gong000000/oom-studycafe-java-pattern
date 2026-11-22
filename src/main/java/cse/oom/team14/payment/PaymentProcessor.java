package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;

public interface PaymentProcessor {
    PaymentMethod method();

    void pay(Member member, long amountWon);

    default void pay(Member member, long amountWon, long cashReceivedWon) {
        pay(member, amountWon);
    }

    void refund(Member member, long amountWon);
}
