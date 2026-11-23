package cse.oom.team14.payment;

public record PaymentRequest(long amountWon, long cashReceivedWon) {
    public PaymentRequest {
        if (amountWon <= 0) throw new IllegalArgumentException("결제 금액은 1원 이상이어야 합니다.");
        if (cashReceivedWon < 0) throw new IllegalArgumentException("받은 현금은 음수일 수 없습니다.");
    }
}
