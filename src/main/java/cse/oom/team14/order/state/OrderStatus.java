package cse.oom.team14.order.state;

public enum OrderStatus {
    RECEIVED("접수"),
    PREPARING("제조중"),
    READY("제조완료"),
    PICKED_UP("수령완료"),
    CANCELED("취소됨");

    private final String label;

    OrderStatus(String label) { this.label = label; }

    public String label() { return label; }
}
