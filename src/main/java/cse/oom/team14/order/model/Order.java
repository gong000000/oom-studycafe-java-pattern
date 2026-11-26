package cse.oom.team14.order.model;

import cse.oom.team14.core.state.Restorable;
import cse.oom.team14.option.OrderOption;
import cse.oom.team14.order.state.OrderOperation;
import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.state.OrderStates;
import cse.oom.team14.order.state.OrderStatus;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Set;
import java.util.UUID;

/** 음료 주문과 주문 상태를 표현하는 도메인 객체다. */
public class Order implements Serializable, Restorable<Order.OrderMemento> {
    private static final long serialVersionUID = 1L;
    private final int orderId;
    private final String memberId;
    private final String memberName;
    private final Drink drink;
    private final int quantity;
    private final Set<OrderOption> options;
    private final String stockEventKey;
    private OrderState state;

    public Order(int orderId, String memberId, String memberName, Drink drink) {
        this(orderId, memberId, memberName, drink, 1, Set.of());
    }

    public Order(int orderId, String memberId, String memberName, Drink drink, int quantity) {
        this(orderId, memberId, memberName, drink, quantity, Set.of());
    }

    public Order(int orderId, String memberId, String memberName, Drink drink, int quantity,
                 Set<OrderOption> options) {
        if (orderId <= 0) throw new IllegalArgumentException("orderId must be positive");
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("memberId");
        if (drink == null) throw new IllegalArgumentException("drink");
        if (quantity <= 0 || quantity > Integer.MAX_VALUE / drink.getPrice()) {
            throw new IllegalArgumentException("유효한 주문 수량이 필요합니다.");
        }
        this.orderId = orderId;
        this.memberId = memberId;
        this.memberName = (memberName == null || memberName.isBlank()) ? memberId : memberName;
        this.drink = drink;
        this.quantity = quantity;
        this.options = Set.copyOf(options == null ? Set.of() : options);
        this.stockEventKey = UUID.randomUUID().toString();
        this.state = OrderStates.received();
    }

/** 역직렬화된 주문 상태의 유효성을 검증한다. */
    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (orderId <= 0 || memberId == null || memberId.isBlank() || memberName == null
                || memberName.isBlank() || drink == null || quantity <= 0 || state == null
                || (stockEventKey != null && stockEventKey.isBlank())) {
            throw new InvalidObjectException("유효하지 않은 주문 저장 데이터입니다.");
        }
        if (options != null && options.stream().anyMatch(option -> option == null)) {
            throw new InvalidObjectException("유효하지 않은 주문 옵션입니다.");
        }
    }

    public void startPreparing()  { state = state.next(OrderOperation.START_PREPARING); }
    public void finishPreparing() { state = state.next(OrderOperation.FINISH_PREPARING); }
    public void pickUp()          { state = state.next(OrderOperation.PICK_UP); }
    public void cancel()          { state = state.next(OrderOperation.CANCEL); }

    public sealed interface OrderMemento permits OrderSnapshot { }

    private record OrderSnapshot(OrderState state) implements OrderMemento {
        private OrderSnapshot {
            if (state == null) throw new IllegalArgumentException("state must not be null");
        }
    }

    @Override
    public OrderMemento snapshot() {
        return new OrderSnapshot(state);
    }

    @Override
    public void restore(OrderMemento memento) {
        if (!(memento instanceof OrderSnapshot snapshot)) {
            throw new IllegalArgumentException("유효하지 않은 주문 스냅샷입니다.");
        }
        this.state = snapshot.state();
    }

    public boolean isReceived() { return getStatus().isReceived(); }
    public OrderState getState() { return state; }
    public OrderStatus getStatus() { return state.status(); }
    public boolean can(OrderOperation operation) { return state.allows(operation); }
    public String getStateName() { return getStatus().label(); }
    public int getOrderId() { return orderId; }
    public String getMemberId() { return memberId; }
    public String getMemberName() { return memberName; }
    public Drink getDrink() { return drink; }
    public int getQuantity() { return quantity == 0 ? 1 : quantity; }

    public String stockEventKey() { return stockEventKey; }
    public Set<OrderOption> getOptions() { return options == null ? Set.of() : Set.copyOf(options); }
    public long getOptionFeeWon() {
        return getOptions().stream().mapToLong(OrderOption::priceWon).sum();
    }
    public int getPrice() {
        return Math.toIntExact(Math.addExact((long) drink.getPrice() * getQuantity(), getOptionFeeWon()));
    }

    public String getDisplayName() {
        return "주문 #" + orderId + " " + drink.getLabel();
    }

    @Override
    public String toString() {
        return "Order[id=" + orderId + ", member=" + memberId + ", drink=" + drink.name()
                + ", state=" + getStateName() + "]";
    }
}
