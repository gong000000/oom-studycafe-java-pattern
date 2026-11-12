package cse.oom.team14.order.state;

import java.io.Serializable;

public interface OrderState extends Serializable {
    OrderStatus status();
    default String getName() { return status().label(); }

    OrderState startPreparing();
    OrderState finishPreparing();
    OrderState pickUp();
    OrderState cancel();

    default boolean isReceived() { return false; }
}
