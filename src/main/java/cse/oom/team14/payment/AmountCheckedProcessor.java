package cse.oom.team14.payment;

/** 금액 검증을 공유하는 결제 처리기 기반 클래스다. */
abstract class AmountCheckedProcessor implements PaymentProcessor {
    protected static void requireAmount(long amountWon) {
        if (amountWon <= 0) throw new IllegalArgumentException("결제 금액은 1원 이상이어야 합니다.");
    }
}
