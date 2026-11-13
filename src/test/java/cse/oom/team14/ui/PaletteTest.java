package cse.oom.team14.ui;

import cse.oom.team14.order.state.CanceledState;
import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.state.OrderStatus;
import cse.oom.team14.order.state.PickedUpState;
import cse.oom.team14.order.state.PreparingState;
import cse.oom.team14.order.state.ReadyState;
import cse.oom.team14.order.state.ReceivedState;
import cse.oom.team14.seat.state.AwayState;
import cse.oom.team14.seat.state.CleaningState;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.OccupiedState;
import cse.oom.team14.seat.state.ReservedState;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStatus;
import java.awt.Color;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaletteTest {
    private final SeatState[] seatStates = {EmptyState.INSTANCE, ReservedState.INSTANCE, OccupiedState.INSTANCE,
            AwayState.INSTANCE, CleaningState.INSTANCE};
    private final OrderState[] orderStates = {ReceivedState.INSTANCE, PreparingState.INSTANCE, ReadyState.INSTANCE,
            PickedUpState.INSTANCE, CanceledState.INSTANCE};

    @Test
    void everySeatStateHasItsOwnColor() {
        Set<Color> colors = new HashSet<>();
        for (SeatState s : seatStates) {
            Color c = SeatPalette.of(s);
            assertTrue(!Color.LIGHT_GRAY.equals(c));
            colors.add(c);
        }
        assertEquals(seatStates.length, colors.size());
    }

    @Test
    void everyOrderStateHasItsOwnColor() {
        Set<Color> colors = new HashSet<>();
        for (OrderState s : orderStates) {
            Color c = OrderPalette.of(s);
            assertTrue(!Color.LIGHT_GRAY.equals(c));
            colors.add(c);
        }
        assertEquals(orderStates.length, colors.size());
    }

    @Test
    void everySeatStatusHasItsOwnColor() {
        Set<Color> colors = new HashSet<>();
        for (SeatStatus s : SeatStatus.values()) colors.add(SeatPalette.of(s));
        assertEquals(SeatStatus.values().length, colors.size());
    }

    @Test
    void everyOrderStatusHasItsOwnColor() {
        Set<Color> colors = new HashSet<>();
        for (OrderStatus s : OrderStatus.values()) colors.add(OrderPalette.of(s));
        assertEquals(OrderStatus.values().length, colors.size());
    }

    @Test
    void everyConcreteStateReportsADistinctStatusAndItsLabelIsTheName() {
        Set<SeatStatus> seen = new HashSet<>();
        for (SeatState s : seatStates) {
            assertTrue(seen.add(s.status()));
            assertEquals(s.status().label(), s.getName());
            assertEquals(SeatPalette.of(s.status()), SeatPalette.of(s));
        }
        Set<OrderStatus> seenOrder = new HashSet<>();
        for (OrderState s : orderStates) {
            assertTrue(seenOrder.add(s.status()));
            assertEquals(s.status().label(), s.getName());
            assertEquals(OrderPalette.of(s.status()), OrderPalette.of(s));
        }
    }

    @Test
    void statusLabelsKeepTheOriginalDisplayNames() {
        assertEquals("빈좌석", EmptyState.INSTANCE.getName());
        assertEquals("퇴실정리중", CleaningState.INSTANCE.getName());
        assertEquals("제조완료", ReadyState.INSTANCE.getName());
        assertEquals("취소됨", CanceledState.INSTANCE.getName());
    }

    @Test
    void orderColorsAreCreatedOnceAndReused() {
        for (OrderStatus status : OrderStatus.values()) {
            assertSame(OrderPalette.of(status), OrderPalette.of(status));
        }
    }
}
