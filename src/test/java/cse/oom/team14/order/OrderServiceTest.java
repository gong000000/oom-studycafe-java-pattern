package cse.oom.team14.order;

import cse.oom.team14.common.command.CommandManager;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Inventory;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderServiceTest {
    private final CommandManager commands = new CommandManager();
    private final OrderBook book = new OrderBook();
    private final Inventory inventory = new Inventory(java.util.Map.of(
            Drink.LATTE, 100, Drink.AMERICANO, 100));
    private final OrderService service = new OrderService(book, commands, inventory, 0);
    private final Member member = new Member("m1", "홍길동", "010-0000-0000");

    @Test
    void placeAddsAnOrderThroughTheCommandHistory() {
        service.place(member, Drink.LATTE);

        assertEquals(1, service.orders().size());
        assertEquals(1, commands.size());

        commands.undo();
        assertEquals(0, service.orders().size());
    }

    @Test
    void theWholeOrderLifecycleRunsThroughTheService() {
        service.place(member, Drink.AMERICANO);
        Order order = service.orders().get(0);

        service.startPreparing(order);
        assertEquals("제조중", order.getStateName());
        service.finishPreparing(order);
        assertEquals("제조완료", order.getStateName());
        service.pickUp(order);
        assertEquals("수령완료", order.getStateName());
        assertEquals(4, commands.size());

        commands.undo();
        assertEquals("제조완료", order.getStateName());
    }

    @Test
    void cancelWorksOnlyOnAReceivedOrderAndIsUndoable() {
        service.place(member, Drink.LATTE);
        Order order = service.orders().get(0);

        service.cancel(order);
        assertEquals("취소됨", order.getStateName());
        commands.undo();
        assertEquals("접수", order.getStateName());

        service.startPreparing(order);
        assertThrows(IllegalStateException.class, () -> service.cancel(order));
        assertEquals(2, commands.size());
    }

    @Test
    void rejectsMissingCollaborators() {
        assertThrows(IllegalArgumentException.class, () -> new OrderService(null, commands, inventory, 0));
        assertThrows(IllegalArgumentException.class, () -> new OrderService(book, null, inventory, 0));
    }
}
