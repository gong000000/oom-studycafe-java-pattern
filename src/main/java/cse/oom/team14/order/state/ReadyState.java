package cse.oom.team14.order.state;

public final class ReadyState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;

    public static final ReadyState INSTANCE = new ReadyState();

    private ReadyState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public String getName() { return "제조완료"; }
    @Override public OrderState pickUp() { return PickedUpState.INSTANCE; }
}
