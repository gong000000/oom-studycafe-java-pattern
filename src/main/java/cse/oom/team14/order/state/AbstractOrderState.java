package cse.oom.team14.order.state;

public abstract class AbstractOrderState implements OrderState {
    private static final long serialVersionUID = 1L;

    protected final OrderState illegal(String action) {
        throw new IllegalStateException("'" + getName() + "' 상태에서는 " + action + "할 수 없습니다.");
    }

    @Override public OrderState startPreparing()  { return illegal("제조 시작"); }
    @Override public OrderState finishPreparing() { return illegal("제조 완료 처리"); }
    @Override public OrderState pickUp()          { return illegal("수령"); }
    @Override public OrderState cancel()          { return illegal("주문 취소"); }
}
