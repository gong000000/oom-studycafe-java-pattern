package cse.oom.team14.payment;

public enum BillItemType {
    SEAT("좌석"),
    DRINK("음료"),
    PASS("정액권"),
    POINT_CHARGE("포인트 충전");

    private final String label;

    BillItemType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
