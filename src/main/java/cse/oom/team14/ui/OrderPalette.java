package cse.oom.team14.ui;

import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.state.OrderStatus;
import java.awt.Color;

public final class OrderPalette {
    private OrderPalette() { }

    public static Color of(OrderState state) {
        return of(state.status());
    }

    public static Color of(OrderStatus status) {
        return switch (status) {
            case RECEIVED  -> new Color(230, 126, 34);
            case PREPARING -> new Color(41, 128, 185);
            case READY     -> new Color(39, 174, 96);
            case PICKED_UP -> Color.GRAY;
            case CANCELED  -> new Color(192, 57, 43);
        };
    }
}
