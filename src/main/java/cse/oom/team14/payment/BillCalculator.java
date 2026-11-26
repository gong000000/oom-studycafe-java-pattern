package cse.oom.team14.payment;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.order.state.OrderStatus;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationAction;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 예약·퇴실 이력·주문에서 미결제 청구서를 계산한다. */
public final class BillCalculator implements BillQuoter {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final ReservationBook reservations;
    private final ReservationHistoryBook history;
    private final OrderBook orders;
    private final PaymentBook payments;
    private final ZoneId zone;

    public BillCalculator(ReservationBook reservations, ReservationHistoryBook history,
                          OrderBook orders, PaymentBook payments, ZoneId zone) {
        if (reservations == null) throw new IllegalArgumentException("예약 저장소가 필요합니다.");
        if (history == null) throw new IllegalArgumentException("예약 이력 저장소가 필요합니다.");
        if (orders == null) throw new IllegalArgumentException("주문 저장소가 필요합니다.");
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        this.reservations = reservations;
        this.history = history;
        this.orders = orders;
        this.payments = payments;
        this.zone = zone;
    }

    public Bill calculate(Member member) {
        if (member == null) throw new IllegalArgumentException("회원이 필요합니다.");
        if (member.isAdmin()) return new Bill(member.getMemberId(), List.of());
        String memberId = member.getMemberId();
        List<BillLine> lines = new ArrayList<>();
        Set<String> billedReservations = new HashSet<>();
        for (Reservation reservation : reservations.all()) {
            if (reservation.memberId().equals(memberId)
                    && reservation.seatFeeWon() > 0
                    && !payments.coversReservation(reservation.id())
                    && billedReservations.add(reservation.id())) {
                lines.add(new BillLine(BillItemType.SEAT, reservation.id(),
                        seatDescription(reservation.seatKey(), reservation.period(), reservation.policyName()),
                        reservation.seatFeeWon()));
            }
        }
        for (ReservationHistoryEntry entry : history.forMember(memberId)) {
            String reservationId = entry.reservationId();
            if (entry.action() == ReservationAction.CHECKED_OUT
                    && reservationId != null
                    && entry.feeWon() > 0
                    && !payments.coversReservation(reservationId)
                    && billedReservations.add(reservationId)) {
                lines.add(new BillLine(BillItemType.SEAT, reservationId,
                        seatDescription(entry.seatKey(), entry.period(), entry.policyName()), entry.feeWon()));
            }
        }
        for (Order order : orders.getOrders()) {
            if (order.getMemberId().equals(memberId)
                    && order.getStatus() != OrderStatus.CANCELED
                    && !payments.coversOrder(order.getOrderId())) {
                lines.add(new BillLine(BillItemType.DRINK, Integer.toString(order.getOrderId()),
                        orderDescription(order), order.getPrice()));
            }
        }
        return new Bill(memberId, lines);
    }

    private String seatDescription(String seatKey, TimeRange period, String policyName) {
        return seatKey + "  "
                + TIME.format(period.start().atZone(zone)) + "~"
                + TIME.format(period.end().atZone(zone)) + "  "
                + policyName;
    }

    private static String orderDescription(Order order) {
        return order.getDrink().getMenuLabel() + " × " + order.getQuantity();
    }
}
