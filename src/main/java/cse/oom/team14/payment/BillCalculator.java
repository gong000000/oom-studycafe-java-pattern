package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.order.state.OrderStatus;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationBook;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class BillCalculator {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final ReservationBook reservations;
    private final OrderBook orders;
    private final PaymentBook payments;
    private final ZoneId zone;

    public BillCalculator(ReservationBook reservations, OrderBook orders, PaymentBook payments, ZoneId zone) {
        if (reservations == null) throw new IllegalArgumentException("예약 저장소가 필요합니다.");
        if (orders == null) throw new IllegalArgumentException("주문 저장소가 필요합니다.");
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        this.reservations = reservations;
        this.orders = orders;
        this.payments = payments;
        this.zone = zone;
    }

    public Bill calculate(Member member) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) return new Bill(member.getMemberId(), List.of());
        List<BillLine> lines = new ArrayList<>();
        for (Reservation reservation : reservations.all()) {
            if (reservation.memberId().equals(member.getMemberId())
                    && reservation.seatFeeWon() > 0
                    && !payments.coversReservation(reservation.id())) {
                lines.add(new BillLine(BillItemType.SEAT, reservation.id(),
                        seatDescription(reservation), reservation.seatFeeWon()));
            }
        }
        for (Order order : orders.getOrders()) {
            if (order.getMemberId().equals(member.getMemberId())
                    && order.getStatus() != OrderStatus.CANCELED
                    && !payments.coversOrder(order.getOrderId())) {
                lines.add(new BillLine(BillItemType.DRINK, Integer.toString(order.getOrderId()),
                        orderDescription(order), order.getPrice()));
            }
        }
        return new Bill(member.getMemberId(), lines);
    }

    private String seatDescription(Reservation reservation) {
        return reservation.seatKey() + "  "
                + TIME.format(reservation.period().start().atZone(zone)) + "~"
                + TIME.format(reservation.period().end().atZone(zone)) + "  "
                + reservation.policyName();
    }

    private static String orderDescription(Order order) {
        return order.getDrink().getMenuLabel() + " × " + order.getQuantity();
    }
}
