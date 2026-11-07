package cse.oom.team14.order.state;

import cse.oom.team14.order.model.Order;
import java.awt.Color;

public class ReceivedState implements OrderState {
    private static final long serialVersionUID = 1L;

    
    public static final ReceivedState INSTANCE = new ReceivedState();

    private ReceivedState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "접수"; }
    @Override public Color getColor() { return new Color(230, 126, 34); }
    @Override public boolean isFinished() { return false; }
    @Override public void startPreparing(Order order) { order.changeState(PreparingState.INSTANCE); }
    @Override public void finishPreparing(Order order) { throw new IllegalStateException("아직 제조를 시작하지 않은 주문입니다."); }
    @Override public void pickUp(Order order) { throw new IllegalStateException("아직 제조가 완료되지 않은 주문입니다."); }
    @Override public void cancel(Order order) { order.changeState(CanceledState.INSTANCE); }
}
