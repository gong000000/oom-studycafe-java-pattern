package cse.oom.team14.ui;

import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStatus;
import java.awt.Color;

/** 좌석 상태별 색상을 제공한다. */
public final class SeatPalette {
    private SeatPalette() { }

    public static Color of(SeatState state) {
        return of(state.status());
    }

    public static Color of(SeatStatus status) {
        return switch (status) {
            case EMPTY    -> Color.WHITE;
            case RESERVED -> Color.YELLOW;
            case OCCUPIED -> Color.GREEN;
            case AWAY     -> Color.ORANGE;
            case CLEANING -> Color.GRAY;
        };
    }
}
