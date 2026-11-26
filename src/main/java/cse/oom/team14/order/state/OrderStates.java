package cse.oom.team14.order.state;

import java.util.List;

/** 주문 상태 싱글턴 목록과 초기 상태를 제공한다. */
public final class OrderStates {
    private static final List<OrderState> ALL = List.of(
            ReceivedState.INSTANCE,
            PreparingState.INSTANCE,
            ReadyState.INSTANCE,
            PickedUpState.INSTANCE,
            CanceledState.INSTANCE);

    private OrderStates() { }

    public static List<OrderState> all() {
        return ALL;
    }

    public static OrderState received() {
        return ReceivedState.INSTANCE;
    }
}
