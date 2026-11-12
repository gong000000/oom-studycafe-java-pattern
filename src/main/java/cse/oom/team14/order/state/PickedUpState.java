package cse.oom.team14.order.state;

public final class PickedUpState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;

    public static final PickedUpState INSTANCE = new PickedUpState();

    private PickedUpState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.PICKED_UP; }
}
