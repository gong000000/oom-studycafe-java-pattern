package cse.oom.team14.order.state;

import cse.oom.team14.core.state.TableTransitions;
import java.util.Map;
import java.util.function.Supplier;

/** 주문 전이표를 해석하는 State 골격이다. */
public abstract class AbstractOrderState implements OrderState {
    private static final long serialVersionUID = 1L;

    protected abstract Map<OrderOperation, Supplier<OrderState>> transitions();

    @Override
    public final OrderState next(OrderOperation operation) {
        return TableTransitions.next(transitions(), operation, status().label());
    }

    @Override
    public final boolean allows(OrderOperation operation) {
        return TableTransitions.allows(transitions(), operation);
    }
}
