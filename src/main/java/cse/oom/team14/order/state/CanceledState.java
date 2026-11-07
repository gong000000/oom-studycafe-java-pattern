package cse.oom.team14.order.state;

import cse.oom.team14.order.model.Order;
import java.awt.Color;

public class CanceledState implements OrderState {
    private static final long serialVersionUID = 1L;

    
    public static final CanceledState INSTANCE = new CanceledState();

    private CanceledState() { }

    
    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "취소됨"; }
    @Override public Color getColor() { return new Color(192, 57, 43); }
    @Override public boolean isFinished() { return true; }
    @Override public void startPreparing(Order order) { throw new IllegalStateException("취소된 주문입니다."); }
    @Override public void finishPreparing(Order order) { throw new IllegalStateException("취소된 주문입니다."); }
    @Override public void pickUp(Order order) { throw new IllegalStateException("취소된 주문입니다."); }
    @Override public void cancel(Order order) { throw new IllegalStateException("이미 취소된 주문입니다."); }
}
