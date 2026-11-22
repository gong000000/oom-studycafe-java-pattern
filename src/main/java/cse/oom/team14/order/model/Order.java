package cse.oom.team14.order.model;

import cse.oom.team14.core.state.Restorable;
import cse.oom.team14.option.OptionPricing;
import cse.oom.team14.option.OrderOption;
import cse.oom.team14.order.state.OrderOperation;
import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.state.OrderStatus;
import cse.oom.team14.order.state.ReceivedState;
import java.io.Serializable;
import java.util.Set;
import java.util.UUID;

public class Order implements Serializable, Restorable<OrderState> {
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
        this.state = ReceivedState.INSTANCE;
    }

    public void startPreparing()  { state = state.startPreparing(); }
    public void finishPreparing() { state = state.finishPreparing(); }
    public void pickUp()          { state = state.pickUp(); }
    public void cancel()          { state = state.cancel(); }

    @Override
    public OrderState snapshot() {
        return state;
    }

    @Override
    public void restore(OrderState state) {
        if (state == null) throw new IllegalArgumentException("snapshot must not be null");
        this.state = state;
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
        return OptionPricing.price(0, getOptions());
    }
    public int getPrice() {
        return Math.toIntExact(OptionPricing.price((long) drink.getPrice() * getQuantity(), getOptions()));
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
