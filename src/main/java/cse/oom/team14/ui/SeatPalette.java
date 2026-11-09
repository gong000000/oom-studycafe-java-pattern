package cse.oom.team14.ui;

import cse.oom.team14.seat.state.AwayState;
import cse.oom.team14.seat.state.CleaningState;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.OccupiedState;
import cse.oom.team14.seat.state.ReservedState;
import cse.oom.team14.seat.state.SeatState;
import java.awt.Color;
import java.util.Map;

public final class SeatPalette {
    private static final Map<SeatState, Color> COLORS = Map.of(
            EmptyState.INSTANCE, Color.WHITE,
            ReservedState.INSTANCE, Color.YELLOW,
            OccupiedState.INSTANCE, Color.GREEN,
            AwayState.INSTANCE, Color.ORANGE,
            CleaningState.INSTANCE, Color.GRAY);

    private SeatPalette() { }

    public static Color of(SeatState state) {
        return COLORS.getOrDefault(state, Color.LIGHT_GRAY);
    }
}
