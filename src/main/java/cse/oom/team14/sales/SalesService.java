package cse.oom.team14.sales;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.payment.PaymentKind;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.Refund;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationAction;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;
import cse.oom.team14.seat.model.Building;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatComponent;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 결제·예약·주문 데이터에서 매출 통계를 계산한다. */
public final class SalesService {
    private final PaymentBook payments;
    private final OrderBook orders;
    private final ReservationBook reservations;
    private final ReservationHistoryBook history;
    private final SeatComponent targetSeats;
    private final ZoneId zone;

    public SalesService(PaymentBook payments, OrderBook orders, ReservationBook reservations,
                        List<Seat> seats, ZoneId zone) {
        this(payments, orders, reservations, null, seats, zone);
    }

    public SalesService(PaymentBook payments, OrderBook orders, ReservationBook reservations,
                        ReservationHistoryBook history, List<Seat> seats, ZoneId zone) {
        this(payments, orders, reservations, history,
                seats == null ? null : Building.from(seats), zone);
    }

    public SalesService(PaymentBook payments, OrderBook orders, ReservationBook reservations,
                        SeatComponent targetSeats, ZoneId zone) {
        this(payments, orders, reservations, null, targetSeats, zone);
    }

    public SalesService(PaymentBook payments, OrderBook orders, ReservationBook reservations,
                        ReservationHistoryBook history, SeatComponent targetSeats, ZoneId zone) {
        if (payments == null) throw new IllegalArgumentException("결제 저장소가 필요합니다.");
        if (orders == null) throw new IllegalArgumentException("주문 저장소가 필요합니다.");
        if (reservations == null) throw new IllegalArgumentException("예약 저장소가 필요합니다.");
        if (targetSeats == null) throw new IllegalArgumentException("좌석 구성이 필요합니다.");
        if (zone == null) throw new IllegalArgumentException("시간대가 필요합니다.");
        this.payments = payments;
        this.orders = orders;
        this.reservations = reservations;
        this.history = history;
        this.targetSeats = targetSeats;
        this.zone = zone;
    }

/** 기간별 결제·환불·이용률 통계를 계산한다. */
    public SalesReport report(LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("조회 기간이 필요합니다.");
        if (to.isBefore(from)) throw new IllegalArgumentException("종료일은 시작일보다 빠를 수 없습니다.");
        Instant start = from.atStartOfDay(zone).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(zone).toInstant();
        List<Payment> paid = payments.payments().stream()
                .filter(payment -> payment.kind() != PaymentKind.POINT_CHARGE)
                .filter(payment -> inRange(payment.paidAt(), start, end))
                .toList();
        List<Refund> refunded = payments.refunds().stream()
                .filter(this::serviceRefund)
                .filter(refund -> inRange(refund.refundedAt(), start, end))
                .toList();
        long revenue = sumPayments(paid);
        long refund = sumRefunds(refunded);
        List<DailySales> daily = daily(from, to, paid, refunded);
        List<MonthlySales> monthly = monthly(daily);
        List<MethodSales> methods = methods(paid, refunded);
        List<DrinkSales> drinks = drinks(paid);
        double averageUtilization = daily.stream()
                .mapToDouble(DailySales::utilizationPercent)
                .average()
                .orElse(0);
        return new SalesReport(from, to, paid.size(), revenue, refund, revenue - refund,
                averageUtilization, daily, monthly, methods, drinks);
    }

    private List<DailySales> daily(LocalDate from, LocalDate to, List<Payment> paid, List<Refund> refunded) {
        List<DailySales> rows = new ArrayList<>();
        List<UsageWindow> windows = usageWindows();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            Instant dayStart = date.atStartOfDay(zone).toInstant();
            Instant dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant();
            List<Payment> dayPaid = paid.stream()
                    .filter(payment -> inRange(payment.paidAt(), dayStart, dayEnd))
                    .toList();
            List<Refund> dayRefunded = refunded.stream()
                    .filter(refund -> inRange(refund.refundedAt(), dayStart, dayEnd))
                    .toList();
            long dayRevenue = sumPayments(dayPaid);
            long dayRefund = sumRefunds(dayRefunded);
            int reservationCount = 0;
            long reservedMinutes = 0;
            for (UsageWindow window : windows) {
                Instant overlapStart = later(window.start(), dayStart);
                Instant overlapEnd = earlier(window.end(), dayEnd);
                if (overlapStart.isBefore(overlapEnd)) {
                    reservationCount++;
                    reservedMinutes += Duration.between(overlapStart, overlapEnd).toMinutes();
                }
            }
            long availableMinutes = (long) targetSeats.seatCount() * 24 * 60;
            double utilization = availableMinutes == 0
                    ? 0
                    : Math.min(100.0, reservedMinutes * 100.0 / availableMinutes);
            rows.add(new DailySales(date, dayPaid.size(), dayRevenue, dayRefund,
                    dayRevenue - dayRefund, reservationCount, utilization));
        }
        return rows;
    }

/** 활성 예약과 퇴실 이력을 이용률 계산용 구간으로 합친다. */
    private List<UsageWindow> usageWindows() {
        List<UsageWindow> windows = new ArrayList<>();
        Set<String> activeIds = new HashSet<>();
        for (Reservation reservation : reservations.all()) {
            windows.add(new UsageWindow(reservation.period().start(), reservation.period().end()));
            activeIds.add(reservation.id());
        }
        if (history != null) {
            Set<String> seen = new HashSet<>(activeIds);
            for (ReservationHistoryEntry entry : history.all()) {
                if (entry.action() != ReservationAction.CHECKED_OUT) continue;
                String key = entry.reservationId() != null ? entry.reservationId() : "history:" + entry.id();
                if (!seen.add(key)) continue;
                windows.add(new UsageWindow(entry.period().start(), entry.period().end()));
            }
        }
        return windows;
    }

    private record UsageWindow(Instant start, Instant end) { }

    private static List<MonthlySales> monthly(List<DailySales> daily) {
        Map<YearMonth, List<DailySales>> grouped = new LinkedHashMap<>();
        for (DailySales row : daily) {
            grouped.computeIfAbsent(YearMonth.from(row.date()), key -> new ArrayList<>()).add(row);
        }
        List<MonthlySales> rows = new ArrayList<>();
        for (Map.Entry<YearMonth, List<DailySales>> entry : grouped.entrySet()) {
            List<DailySales> values = entry.getValue();
            int count = values.stream().mapToInt(DailySales::paymentCount).sum();
            long revenue = values.stream().mapToLong(DailySales::revenueWon).sum();
            long refund = values.stream().mapToLong(DailySales::refundWon).sum();
            double utilization = values.stream().mapToDouble(DailySales::utilizationPercent).average().orElse(0);
            rows.add(new MonthlySales(entry.getKey(), count, revenue, refund, revenue - refund, utilization));
        }
        return rows;
    }

    private List<MethodSales> methods(List<Payment> paid, List<Refund> refunded) {
        Map<PaymentMethod, long[]> totals = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethod method : PaymentMethod.values()) {
            totals.put(method, new long[3]);
        }
        for (Payment payment : paid) {
            long[] values = totals.get(payment.method());
            values[0]++;
            values[1] = Math.addExact(values[1], payment.amountWon());
        }
        for (Refund refund : refunded) {
            Payment payment = payments.require(refund.paymentId());
            long[] values = totals.get(payment.method());
            values[2] = Math.addExact(values[2], refund.amountWon());
        }
        List<MethodSales> rows = new ArrayList<>();
        for (PaymentMethod method : PaymentMethod.values()) {
            long[] values = totals.get(method);
            rows.add(new MethodSales(method, (int) values[0], values[1], values[2], values[1] - values[2]));
        }
        return rows;
    }

    private List<DrinkSales> drinks(List<Payment> paid) {
        Map<Drink, long[]> totals = new EnumMap<>(Drink.class);
        for (Payment payment : paid) {
            if (payments.remainingWon(payment) <= 0) continue;
            for (int orderId : payment.orderIds()) {
                Order order = orders.find(orderId).orElse(null);
                if (order == null) continue;
                long[] values = totals.computeIfAbsent(order.getDrink(), key -> new long[2]);
                values[0] += order.getQuantity();
                values[1] = Math.addExact(values[1], order.getPrice());
            }
        }
        return totals.entrySet().stream()
                .map(entry -> new DrinkSales(entry.getKey(), (int) entry.getValue()[0], entry.getValue()[1]))
                .sorted(Comparator.comparingLong(DrinkSales::revenueWon).reversed()
                        .thenComparing(row -> row.drink().name()))
                .toList();
    }

    private static long sumPayments(List<Payment> payments) {
        long total = 0;
        for (Payment payment : payments) total = Math.addExact(total, payment.amountWon());
        return total;
    }

    private static long sumRefunds(List<Refund> refunds) {
        long total = 0;
        for (Refund refund : refunds) total = Math.addExact(total, refund.amountWon());
        return total;
    }

    private boolean serviceRefund(Refund refund) {
        return payments.find(refund.paymentId())
                .map(payment -> payment.kind() != PaymentKind.POINT_CHARGE)
                .orElse(false);
    }

    private static boolean inRange(Instant instant, Instant start, Instant end) {
        return !instant.isBefore(start) && instant.isBefore(end);
    }

    private static Instant later(Instant first, Instant second) {
        return first.isAfter(second) ? first : second;
    }

    private static Instant earlier(Instant first, Instant second) {
        return first.isBefore(second) ? first : second;
    }
}
