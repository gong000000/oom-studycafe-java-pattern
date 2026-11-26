package cse.oom.team14.order.state;

import java.util.Map;
import java.util.function.Supplier;

/** 취소된 주문 상태다. */
public final class CanceledState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;
    private static final Map<OrderOperation, Supplier<OrderState>> TRANSITIONS = Map.of();

    public static final CanceledState INSTANCE = new CanceledState();

    private CanceledState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.CANCELED; }
    @Override protected Map<OrderOperation, Supplier<OrderState>> transitions() { return TRANSITIONS; }
}
