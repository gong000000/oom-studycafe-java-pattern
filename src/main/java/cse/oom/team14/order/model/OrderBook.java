package cse.oom.team14.order.model;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.option.OrderOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class OrderBook {
    private final List<Order> orders = new ArrayList<>();
    private int nextId = 1;

    public OrderBook() { }

    public OrderBook(List<Order> loaded) {
        for (Order order : loaded) {
            orders.add(order);
            nextId = Math.max(nextId, order.getOrderId() + 1);
        }
    }

    public Order createOrder(Member member, Drink drink) {
        return createOrder(member, drink, 1);
    }

    public Order createOrder(Member member, Drink drink, int quantity) {
        return createOrder(member, drink, quantity, Set.of());
    }

    public Order createOrder(Member member, Drink drink, int quantity, Set<OrderOption> options) {
        if (member == null) throw new IllegalArgumentException("member must not be null");
        Order order = new Order(nextId, member.getMemberId(), member.getName(), drink, quantity, options);
        nextId++;
        return order;
    }

    public void add(Order order) {
        if (order == null) throw new IllegalArgumentException("order must not be null");
        if (orders.contains(order)) throw new IllegalStateException("이미 접수된 주문입니다.");
        orders.add(order);
    }

    public void remove(Order order) {
        if (!orders.remove(order)) throw new IllegalStateException("주문 목록에 없는 주문입니다.");
    }

    public List<Order> getOrders() {
        return Collections.unmodifiableList(new ArrayList<>(orders));
    }

    public java.util.Optional<Order> find(int orderId) {
        return orders.stream().filter(order -> order.getOrderId() == orderId).findFirst();
    }

    public int size() { return orders.size(); }
}
