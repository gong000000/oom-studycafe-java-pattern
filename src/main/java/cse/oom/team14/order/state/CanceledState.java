package cse.oom.team14.order.state;

public final class CanceledState extends AbstractOrderState {
    private static final long serialVersionUID = 1L;

    public static final CanceledState INSTANCE = new CanceledState();

    private CanceledState() { }

    private Object readResolve() { return INSTANCE; }

    @Override public OrderStatus status() { return OrderStatus.CANCELED; }
    @Override public boolean holdsStock() { return false; }
}
