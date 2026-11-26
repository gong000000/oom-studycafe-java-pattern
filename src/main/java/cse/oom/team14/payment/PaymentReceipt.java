package cse.oom.team14.payment;

/** 결제 결과와 청구서 스냅샷을 묶는다. */
public record PaymentReceipt(Payment payment, Bill bill) {
    public PaymentReceipt {
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        if (bill == null) throw new IllegalArgumentException("청구서가 필요합니다.");
    }
}
