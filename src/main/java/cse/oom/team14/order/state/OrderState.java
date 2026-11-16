package cse.oom.team14.order.state;

import java.io.Serializable;

public interface OrderState extends Serializable {
    OrderStatus status();
    default String getName() { return status().label(); }
    default boolean holdsStock() { return true; }
    default boolean isReceived() { return false; }

    OrderState startPreparing();
    OrderState finishPreparing();
    OrderState pickUp();
    OrderState cancel();
}
