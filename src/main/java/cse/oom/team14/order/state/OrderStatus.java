package cse.oom.team14.order.state;

public enum OrderStatus {
    RECEIVED("접수", true, true),
    PREPARING("제조중", true, false),
    READY("제조완료", true, false),
    PICKED_UP("수령완료", true, false),
    CANCELED("취소됨", false, false);

    private final String label;
    private final boolean holdsStock;
    private final boolean received;

    OrderStatus(String label, boolean holdsStock, boolean received) {
        this.label = label;
        this.holdsStock = holdsStock;
        this.received = received;
    }

    public String label() { return label; }
    public boolean holdsStock() { return holdsStock; }
    public boolean isReceived() { return received; }
}
