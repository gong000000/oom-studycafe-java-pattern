package cse.oom.team14.payment;

public enum PaymentMethod {
    CARD("카드"),
    CASH("현금"),
    POINT("포인트");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
