package cse.oom.team14.order.state;

import cse.oom.team14.order.model.Order;
import java.awt.Color;

public class PreparingState implements OrderState {
    private static final long serialVersionUID = 1L;

    
    public static final PreparingState INSTANCE = new PreparingState();

    private PreparingState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "제조중"; }
    @Override public Color getColor() { return new Color(41, 128, 185); }
    @Override public boolean isFinished() { return false; }
    @Override public void startPreparing(Order order) { throw new IllegalStateException("이미 제조 중인 주문입니다."); }
    @Override public void finishPreparing(Order order) { order.changeState(ReadyState.INSTANCE); }
    @Override public void pickUp(Order order) { throw new IllegalStateException("제조가 아직 끝나지 않았습니다."); }
    @Override public void cancel(Order order) { throw new IllegalStateException("제조가 시작된 주문은 취소할 수 없습니다."); }
}
