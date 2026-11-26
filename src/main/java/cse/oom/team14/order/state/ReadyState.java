package cse.oom.team14.order.state;

import java.util.Map;
import java.util.function.Supplier;

/** 제조 완료 주문 상태다. */
public final class ReadyState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;
    private static final Map<OrderOperation, Supplier<OrderState>> TRANSITIONS =
            Map.of(OrderOperation.PICK_UP, () -> PickedUpState.INSTANCE);

    public static final ReadyState INSTANCE = new ReadyState();

    private ReadyState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.READY; }
    @Override protected Map<OrderOperation, Supplier<OrderState>> transitions() { return TRANSITIONS; }
}
