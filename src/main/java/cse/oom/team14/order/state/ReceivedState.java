package cse.oom.team14.order.state;

import java.util.Map;
import java.util.function.Supplier;

public final class ReceivedState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;
    private static final Map<OrderOperation, Supplier<OrderState>> TRANSITIONS = Map.of(
            OrderOperation.START_PREPARING, () -> PreparingState.INSTANCE,
            OrderOperation.CANCEL, () -> CanceledState.INSTANCE);

    public static final ReceivedState INSTANCE = new ReceivedState();

    private ReceivedState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.RECEIVED; }
    @Override protected Map<OrderOperation, Supplier<OrderState>> transitions() { return TRANSITIONS; }
}
