package cse.oom.team14.ui;

import cse.oom.team14.order.state.CanceledState;
import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.state.PickedUpState;
import cse.oom.team14.order.state.PreparingState;
import cse.oom.team14.order.state.ReadyState;
import cse.oom.team14.order.state.ReceivedState;
import java.awt.Color;
import java.util.Map;

public final class OrderPalette {
    private static final Map<OrderState, Color> COLORS = Map.of(
            ReceivedState.INSTANCE, new Color(230, 126, 34),
            PreparingState.INSTANCE, new Color(41, 128, 185),
            ReadyState.INSTANCE, new Color(39, 174, 96),
            PickedUpState.INSTANCE, Color.GRAY,
            CanceledState.INSTANCE, new Color(192, 57, 43));

    private OrderPalette() { }

    public static Color of(OrderState state) {
        return COLORS.getOrDefault(state, Color.LIGHT_GRAY);
    }
}
