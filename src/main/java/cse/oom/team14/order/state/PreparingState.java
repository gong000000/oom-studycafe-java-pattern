package cse.oom.team14.order.state;

import java.util.Map;
import java.util.function.Supplier;

/** 제조 중 주문 상태다. */
public final class PreparingState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;
    private static final Map<OrderOperation, Supplier<OrderState>> TRANSITIONS =
            Map.of(OrderOperation.FINISH_PREPARING, () -> ReadyState.INSTANCE);

    public static final PreparingState INSTANCE = new PreparingState();

    private PreparingState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.PREPARING; }
    @Override protected Map<OrderOperation, Supplier<OrderState>> transitions() { return TRANSITIONS; }
}
