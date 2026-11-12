package cse.oom.team14.order.state;

public final class ReceivedState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;

    public static final ReceivedState INSTANCE = new ReceivedState();

    private ReceivedState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.RECEIVED; }
    @Override public boolean isReceived() { return true; }
    @Override public OrderState startPreparing() { return PreparingState.INSTANCE; }
    @Override public OrderState cancel() { return CanceledState.INSTANCE; }
}
