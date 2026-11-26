package cse.oom.team14.ui;

import cse.oom.team14.order.state.OrderState;
import cse.oom.team14.order.state.OrderStatus;
import java.awt.Color;
import java.util.EnumMap;
import java.util.Map;

/** 주문 상태별 색상을 제공한다. */
public final class OrderPalette {
    private static final Map<OrderStatus, Color> COLORS = new EnumMap<>(OrderStatus.class);

    static {
        COLORS.put(OrderStatus.RECEIVED,  new Color(230, 126, 34));
        COLORS.put(OrderStatus.PREPARING, new Color(41, 128, 185));
        COLORS.put(OrderStatus.READY,     new Color(39, 174, 96));
        COLORS.put(OrderStatus.PICKED_UP, Color.GRAY);
        COLORS.put(OrderStatus.CANCELED,  new Color(192, 57, 43));
    }

    private OrderPalette() { }

    public static Color of(OrderState state) {
        return of(state.status());
    }

    public static Color of(OrderStatus status) {
        return COLORS.get(status);
    }
}
