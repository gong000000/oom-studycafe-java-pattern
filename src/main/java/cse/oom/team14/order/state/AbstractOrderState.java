package cse.oom.team14.order.state;

import cse.oom.team14.core.state.TableTransitions;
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
        return TableTransitions.allows(transitions(), operation);
    }

    private OrderState next(OrderOperation operation) {
        return TableTransitions.next(transitions(), operation, status().label());
    }
}
