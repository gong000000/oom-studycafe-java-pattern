package cse.oom.team14.order.state;

/** 주문 상태 라벨과 접수 여부를 정의한다. */
public enum OrderStatus {
    RECEIVED("접수", true),
    PREPARING("제조중", false),
    READY("제조완료", false),
    PICKED_UP("수령완료", false),
    CANCELED("취소됨", false);

    private final String label;
    private final boolean received;

    OrderStatus(String label, boolean received) {
        this.label = label;
        this.received = received;
    }

    public String label() { return label; }
    public boolean isReceived() { return received; }
}
