package cse.oom.team14.order.state;

import cse.oom.team14.order.model.Order;
import java.awt.Color;

public class ReadyState implements OrderState {
    private static final long serialVersionUID = 1L;

    
    public static final ReadyState INSTANCE = new ReadyState();

    private ReadyState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "제조완료"; }
    @Override public Color getColor() { return new Color(39, 174, 96); }
    @Override public boolean isFinished() { return false; }
    @Override public void startPreparing(Order order) { throw new IllegalStateException("이미 제조가 끝난 주문입니다."); }
    @Override public void finishPreparing(Order order) { throw new IllegalStateException("이미 제조가 끝난 주문입니다."); }
    @Override public void pickUp(Order order) { order.changeState(PickedUpState.INSTANCE); }
    @Override public void cancel(Order order) { throw new IllegalStateException("제조가 끝난 주문은 취소할 수 없습니다."); }
}
