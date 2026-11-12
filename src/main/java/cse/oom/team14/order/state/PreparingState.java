package cse.oom.team14.order.state;

public final class PreparingState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;

    public static final PreparingState INSTANCE = new PreparingState();

    private PreparingState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.PREPARING; }
    @Override public OrderState finishPreparing() { return ReadyState.INSTANCE; }
}
