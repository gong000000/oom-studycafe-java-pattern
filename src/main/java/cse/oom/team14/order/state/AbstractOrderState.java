package cse.oom.team14.order.state;

import cse.oom.team14.core.state.IllegalTransition;
import java.util.Map;
import java.util.function.Supplier;

public abstract class AbstractOrderState implements OrderState {
    private static final long serialVersionUID = 1L;

    protected abstract Map<OrderOperation, Supplier<OrderState>> transitions();

    @Override public OrderState startPreparing()  { return next(OrderOperation.START_PREPARING); }
    @Override public OrderState finishPreparing() { return next(OrderOperation.FINISH_PREPARING); }
    @Override public OrderState pickUp()          { return next(OrderOperation.PICK_UP); }
    @Override public OrderState cancel()          { return next(OrderOperation.CANCEL); }

    @Override
    public boolean allows(OrderOperation operation) {
        if (operation == null) throw new IllegalArgumentException("operation must not be null");
        return transitions().containsKey(operation);
    }

    private OrderState next(OrderOperation operation) {
        Supplier<OrderState> next = transitions().get(operation);
        if (next == null) throw IllegalTransition.of(status().label(), operation.label());
        return next.get();
    }
}
