package cse.oom.team14.order.state;

public enum OrderOperation {
    START_PREPARING("조리 시작"),
    FINISH_PREPARING("조리 완료 처리"),
    PICK_UP("수령"),
    CANCEL("주문 취소");

    private final String label;

    OrderOperation(String label) {
        this.label = label;
    }

    public String label() { return label; }
}
