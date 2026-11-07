package cse.oom.team14.order.state;

import cse.oom.team14.order.model.Order;
import java.awt.Color;
import java.io.Serializable;

public interface OrderState extends Serializable {
    String getName();
    Color getColor();
    
    boolean isFinished();
    void startPreparing(Order order);
    void finishPreparing(Order order);
    void pickUp(Order order);
    void cancel(Order order);
}
