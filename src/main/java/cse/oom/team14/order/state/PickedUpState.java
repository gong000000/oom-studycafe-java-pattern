package cse.oom.team14.order.state;

import cse.oom.team14.order.model.Order;
import java.awt.Color;

public class PickedUpState implements OrderState {
    private static final long serialVersionUID = 1L;

    
    public static final PickedUpState INSTANCE = new PickedUpState();

    private PickedUpState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "수령완료"; }
    @Override public Color getColor() { return Color.GRAY; }
    @Override public boolean isFinished() { return true; }
    @Override public void startPreparing(Order order) { throw new IllegalStateException("이미 수령한 주문입니다."); }
    @Override public void finishPreparing(Order order) { throw new IllegalStateException("이미 수령한 주문입니다."); }
    @Override public void pickUp(Order order) { throw new IllegalStateException("이미 수령한 주문입니다."); }
    @Override public void cancel(Order order) { throw new IllegalStateException("이미 수령한 주문은 취소할 수 없습니다."); }
}
