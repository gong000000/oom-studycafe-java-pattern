package cse.oom.team14.order.state;

import cse.oom.team14.common.state.IllegalTransition;

public abstract class AbstractOrderState implements OrderState {
    private static final long serialVersionUID = 1L;

    protected final OrderState illegal(String action) {
        throw IllegalTransition.of(getName(), action);
    }

    @Override public OrderState startPreparing()  { return illegal("제조 시작"); }
    @Override public OrderState finishPreparing() { return illegal("제조 완료 처리"); }
    @Override public OrderState pickUp()          { return illegal("수령"); }
    @Override public OrderState cancel()          { return illegal("주문 취소"); }
}
