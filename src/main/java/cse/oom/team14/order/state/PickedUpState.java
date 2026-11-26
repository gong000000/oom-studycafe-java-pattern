package cse.oom.team14.order.state;

import java.util.Map;
import java.util.function.Supplier;

/** 수령 완료 주문 상태다. */
public final class PickedUpState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;
    private static final Map<OrderOperation, Supplier<OrderState>> TRANSITIONS = Map.of();

    public static final PickedUpState INSTANCE = new PickedUpState();

    private PickedUpState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.PICKED_UP; }
    @Override protected Map<OrderOperation, Supplier<OrderState>> transitions() { return TRANSITIONS; }
}
