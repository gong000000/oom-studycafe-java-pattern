package cse.oom.team14.order.state;

import java.io.Serializable;

public interface OrderState extends Serializable {
    OrderStatus status();

    OrderState startPreparing();
    OrderState finishPreparing();
    OrderState pickUp();
    OrderState cancel();

    boolean allows(OrderOperation operation);
}
