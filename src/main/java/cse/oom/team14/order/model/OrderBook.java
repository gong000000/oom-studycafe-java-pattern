package cse.oom.team14.order.model;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.option.OrderOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** 주문 목록과 주문 번호 채번을 관리한다. */
public class OrderBook {
    private final List<Order> orders = new ArrayList<>();
    private int nextId = 1;

    public OrderBook() { }

    public OrderBook(List<Order> loaded) {
        if (loaded == null) throw new IllegalArgumentException("주문 목록이 필요합니다.");
        for (Order order : loaded) {
            add(order);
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

/** 주문 번호 채번과 주문 등록을 원자적으로 처리한다. */
    public Order recordOrder(Member member, Drink drink, int quantity, Set<OrderOption> options) {
        if (member == null) throw new IllegalArgumentException("member must not be null");
        Order order = new Order(nextId, member.getMemberId(), member.getName(), drink, quantity, options);
        add(order);
        return order;
    }

    public void add(Order order) {
        if (order == null) throw new IllegalArgumentException("order must not be null");
        if (find(order.getOrderId()).isPresent()) {
            throw new IllegalStateException("이미 접수된 주문 번호입니다: " + order.getOrderId());
        }
        orders.add(order);
        nextId = Math.max(nextId, order.getOrderId() + 1);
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
