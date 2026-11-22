package cse.oom.team14.payment;

public enum PaymentKind {
    SERVICE("서비스 결제"),
    PASS("정액권 구매"),
    POINT_CHARGE("포인트 충전");

    private final String label;

    PaymentKind(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
