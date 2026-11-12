package cse.oom.team14.order.state;

import java.io.Serializable;

public interface OrderState extends Serializable {
    String getName();
    OrderState startPreparing();
    OrderState finishPreparing();
    OrderState pickUp();
    OrderState cancel();

    default boolean isReceived() { return false; }
}
