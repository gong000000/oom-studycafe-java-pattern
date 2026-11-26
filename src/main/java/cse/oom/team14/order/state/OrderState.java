package cse.oom.team14.order.state;

import java.io.Serializable;

/** 주문 상태와 next 전이 계약을 정의한다. */
public interface OrderState extends Serializable {
    OrderStatus status();

    OrderState next(OrderOperation operation);

    boolean allows(OrderOperation operation);
}
