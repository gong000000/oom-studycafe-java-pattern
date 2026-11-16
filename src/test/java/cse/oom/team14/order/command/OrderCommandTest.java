package cse.oom.team14.order.command;

import cse.oom.team14.common.command.*;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.Inventory;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.order.state.CanceledState;
import cse.oom.team14.order.state.PickedUpState;
import cse.oom.team14.order.state.PreparingState;
import cse.oom.team14.order.state.ReadyState;
import cse.oom.team14.order.state.ReceivedState;
import cse.oom.team14.member.model.Member;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderCommandTest {
    private final Member member = new Member("m1", "홍길동", "010-0000-0000");
    private final Inventory inventory = new Inventory(java.util.Map.of(
            Drink.AMERICANO, 100, Drink.LATTE, 100));

    private Order placedOrder(OrderBook book) {
        new PlaceOrderCommand(book, inventory, member, Drink.AMERICANO).execute();
        return book.getOrders().get(book.size() - 1);
    }

    @Test
    void placeOrderCreatesOrderInsideCommandAndUndoRemoves() {
        OrderBook book = new OrderBook();
        Command place = new PlaceOrderCommand(book, inventory, member, Drink.LATTE);
        assertEquals(0, book.size());

        place.execute();
        assertEquals(1, book.size());
        assertEquals(1, book.getOrders().get(0).getOrderId());
        assertEquals("m1", book.getOrders().get(0).getMemberId());

        place.undo();
        assertEquals(0, book.size());
    }

    @Test
    void creatingCommandDoesNotConsumeOrderId() {
        OrderBook book = new OrderBook();
        new PlaceOrderCommand(book, inventory, member, Drink.LATTE);
        new PlaceOrderCommand(book, inventory, member, Drink.LATTE).execute();
        assertEquals(1, book.getOrders().get(0).getOrderId());
    }

    @Test
    void placeOrderCanBeRedoneAfterUndoWithSameOrder() {
        OrderBook book = new OrderBook();
        CommandManager m = new CommandManager();
        m.execute(new PlaceOrderCommand(book, inventory, member, Drink.LATTE));
        Order first = book.getOrders().get(0);
        m.undo();
        m.redo();
        assertEquals(1, book.size());
        assertSame(first, book.getOrders().get(0));
        assertEquals(1, first.getOrderId());
    }

    @Test
    void placeOrderUndoBlockedOnceProcessingStarted() {
        OrderBook book = new OrderBook();
        Command place = new PlaceOrderCommand(book, inventory, member, Drink.LATTE);
        place.execute();
        book.getOrders().get(0).startPreparing();

        assertThrows(IllegalStateException.class, place::undo);
        assertEquals(1, book.size());
    }

    @Test
    void placeOrderCannotRunTwiceOrUndoBeforeRun() {
        OrderBook book = new OrderBook();
        Command place = new PlaceOrderCommand(book, inventory, member, Drink.LATTE);
        assertThrows(IllegalStateException.class, place::undo);
        place.execute();
        assertThrows(IllegalStateException.class, place::execute);
    }

    @Test
    void placeOrderDescriptionBeforeAndAfterExecute() {
        OrderBook book = new OrderBook();
        Command place = new PlaceOrderCommand(book, inventory, member, Drink.AMERICANO);
        assertEquals("주문 — 아메리카노 (홍길동)", place.getDescription());
        place.execute();
        assertEquals("주문 #1 아메리카노 — 주문 (홍길동)", place.getDescription());
    }

    @Test
    void placeOrderDescriptionFallsBackToMemberIdWhenNameMissing() {
        OrderBook book = new OrderBook();
        Member anonymous = new Member("m9", null, "010");
        assertEquals("주문 — 아메리카노 (m9)", new PlaceOrderCommand(book, inventory, anonymous, Drink.AMERICANO).getDescription());
    }

    @Test
    void placeOrderRejectsNulls() {
        OrderBook book = new OrderBook();
        assertThrows(IllegalArgumentException.class, () -> new PlaceOrderCommand(null, inventory, member, Drink.LATTE));
        assertThrows(IllegalArgumentException.class, () -> new PlaceOrderCommand(book, inventory, null, Drink.LATTE));
        assertThrows(IllegalArgumentException.class, () -> new PlaceOrderCommand(book, inventory, member, null));
    }

    @Test
    void fullOrderLifecycleThroughCommandsAndBack() {
        OrderBook book = new OrderBook();
        CommandManager m = new CommandManager();

        m.execute(new PlaceOrderCommand(book, inventory, member, Drink.AMERICANO));
        Order order = book.getOrders().get(0);
        m.execute(OrderCommands.startPreparing(order));
        m.execute(OrderCommands.finishPreparing(order));
        m.execute(OrderCommands.pickUp(order));
        assertSame(PickedUpState.INSTANCE, order.getState());

        m.undo();
        assertSame(ReadyState.INSTANCE, order.getState());
        m.undo();
        assertSame(PreparingState.INSTANCE, order.getState());
        m.undo();
        assertSame(ReceivedState.INSTANCE, order.getState());
        m.undo();
        assertEquals(0, book.size());
    }

    @Test
    void cancelOrderExecuteAndUndo() {
        OrderBook book = new OrderBook();
        Order order = placedOrder(book);
        Command cancel = OrderCommands.cancel(order, inventory);
        cancel.execute();
        assertSame(CanceledState.INSTANCE, order.getState());
        cancel.undo();
        assertSame(ReceivedState.INSTANCE, order.getState());
    }

    @Test
    void illegalOrderCommandLeavesNoTrace() {
        OrderBook book = new OrderBook();
        Order order = placedOrder(book);
        CommandManager m = new CommandManager();
        assertThrows(IllegalStateException.class, () -> m.execute(OrderCommands.pickUp(order)));
        assertEquals(0, m.size());
        assertSame(ReceivedState.INSTANCE, order.getState());
    }

    @Test
    void orderUndoMustNotOverwriteStateChangedAfterwards() {
        OrderBook book = new OrderBook();
        Order order = placedOrder(book);
        Command start = OrderCommands.startPreparing(order);
        start.execute();
        order.finishPreparing();

        assertThrows(IllegalStateException.class, start::undo);
        assertSame(ReadyState.INSTANCE, order.getState());
    }

    @Test
    void orderCommandDescriptions() {
        OrderBook book = new OrderBook();
        Order order = placedOrder(book);
        assertEquals("주문 #1 아메리카노 — 제조시작", OrderCommands.startPreparing(order).getDescription());
        assertEquals("주문 #1 아메리카노 — 제조완료", OrderCommands.finishPreparing(order).getDescription());
        assertEquals("주문 #1 아메리카노 — 수령", OrderCommands.pickUp(order).getDescription());
        assertEquals("주문 #1 아메리카노 — 주문취소", OrderCommands.cancel(order, inventory).getDescription());
    }

    @Test
    void nullOrderRejected() {
        assertThrows(IllegalArgumentException.class, () -> OrderCommands.startPreparing(null));
    }
}
