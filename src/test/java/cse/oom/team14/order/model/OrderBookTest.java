package cse.oom.team14.order.model;

import cse.oom.team14.member.model.Member;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderBookTest {
    private final Member member = new Member("m1", "홍길동", "010");

    @Test
    void issuesSequentialIds() {
        OrderBook book = new OrderBook();
        assertEquals(1, book.createOrder(member, Drink.LATTE).getOrderId());
        assertEquals(2, book.createOrder(member, Drink.LATTE).getOrderId());
    }

    @Test
    void createOrderDoesNotAddToList() {
        OrderBook book = new OrderBook();
        book.createOrder(member, Drink.LATTE);
        assertEquals(0, book.size());
    }

    @Test
    void recordOrderAddsAndIssuesTheNextIdAtomically() {
        OrderBook book = new OrderBook();

        Order first = book.recordOrder(member, Drink.LATTE, 2, java.util.Set.of());
        Order second = book.recordOrder(member, Drink.AMERICANO, 1, java.util.Set.of());

        assertEquals(1, first.getOrderId());
        assertEquals(2, second.getOrderId());
        assertEquals(List.of(first, second), book.getOrders());
        assertEquals(3, book.createOrder(member, Drink.LATTE).getOrderId());
    }

    @Test
    void idsContinueAfterLoadingSavedOrders() {
        Order a = new Order(3, "m1", "홍길동", Drink.LATTE);
        Order b = new Order(7, "m1", "홍길동", Drink.ICED_TEA);
        OrderBook book = new OrderBook(List.of(a, b));
        assertEquals(2, book.size());
        assertEquals(8, book.createOrder(member, Drink.LATTE).getOrderId());
    }

    @Test
    void addAndRemove() {
        OrderBook book = new OrderBook();
        Order order = book.createOrder(member, Drink.LATTE);
        book.add(order);
        assertThrows(IllegalStateException.class, () -> book.add(order));
        book.remove(order);
        assertEquals(0, book.size());
        assertThrows(IllegalStateException.class, () -> book.remove(order));
    }

    @Test
    void returnedListIsReadOnlyCopy() {
        OrderBook book = new OrderBook();
        Order order = book.createOrder(member, Drink.LATTE);
        book.add(order);
        List<Order> snapshot = book.getOrders();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(order));
    }

    @Test
    void duplicateOrderIdsAreRejectedEvenForDifferentObjects() {
        OrderBook book = new OrderBook();
        book.add(new Order(5, "m1", "홍길동", Drink.LATTE));

        assertThrows(IllegalStateException.class,
                () -> book.add(new Order(5, "m1", "홍길동", Drink.ICED_TEA)));
        assertEquals(1, book.size());
    }

    @Test
    void nullMemberRejected() {
        assertThrows(IllegalArgumentException.class, () -> new OrderBook().createOrder(null, Drink.LATTE));
        assertThrows(IllegalArgumentException.class, () -> new OrderBook(null));
    }
}
