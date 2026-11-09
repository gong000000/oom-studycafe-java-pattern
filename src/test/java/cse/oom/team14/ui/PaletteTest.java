package cse.oom.team14.ui;

import cse.oom.team14.order.state.CanceledState;
import cse.oom.team14.order.state.OrderState;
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
    void unknownStateFallsBackToLightGray() {
        SeatState custom = new cse.oom.team14.seat.state.AbstractSeatState() {
            @Override public String getName() { return "custom"; }
        };
        assertEquals(Color.LIGHT_GRAY, SeatPalette.of(custom));
    }
}
