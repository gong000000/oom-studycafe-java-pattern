package cse.oom.team14.sales;

import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.payment.PaymentKind;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.Refund;
import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationAction;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;
import cse.oom.team14.seat.model.Building;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatFactories;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SalesServiceTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Instant DAY1 = Instant.parse("2026-11-20T01:00:00Z");
    private static final Instant DAY2 = Instant.parse("2026-11-21T01:00:00Z");

    @Test
    void reportAggregatesRevenueRefundsMethodsDrinksAndUtilization() {
        PaymentBook payments = new PaymentBook();
        payments.add(new Payment("p1", "m1", 10_000, PaymentMethod.CARD, DAY1,
                "좌석·음료", List.of("r1"), List.of(1)));
        payments.add(new Payment("p2", "m1", 5_000, PaymentMethod.POINT, DAY2,
                "좌석·음료", List.of("r2"), List.of(2)));
        payments.addRefund(new Refund("f1", "p1", 2_000, DAY2.plusSeconds(3_600), "부분 환불"));

        SalesReport report = service(payments).report(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 21));

        assertEquals(15_000, report.revenueWon());
        assertEquals(2_000, report.refundWon());
        assertEquals(13_000, report.netRevenueWon());
        assertEquals(2, report.paymentCount());
        assertEquals(2, report.daily().size());
        assertEquals(10_000, report.daily().get(0).revenueWon());
        assertEquals(0, report.daily().get(0).refundWon());
        assertEquals(5_000, report.daily().get(1).revenueWon());
        assertEquals(2_000, report.daily().get(1).refundWon());
        assertEquals(3_000, report.daily().get(1).netRevenueWon());
        assertTrue(report.daily().get(0).utilizationPercent() > report.daily().get(1).utilizationPercent());
        assertEquals(1, report.monthly().size());
        assertEquals(15_000, report.monthly().getFirst().revenueWon());

        MethodSales card = report.methods().stream()
                .filter(row -> row.method() == PaymentMethod.CARD).findFirst().orElseThrow();
        MethodSales point = report.methods().stream()
                .filter(row -> row.method() == PaymentMethod.POINT).findFirst().orElseThrow();
        assertEquals(10_000, card.revenueWon());
        assertEquals(2_000, card.refundWon());
        assertEquals(8_000, card.netRevenueWon());
        assertEquals(5_000, point.netRevenueWon());
        assertEquals(2, report.drinks().size());
        assertEquals(Drink.LATTE, report.drinks().getFirst().drink());
        assertEquals(2, report.drinks().getFirst().quantity());
        assertEquals(7_000, report.drinks().getFirst().revenueWon());
    }

    @Test
    void pointChargeIsNotCountedAsServiceRevenue() {
        PaymentBook payments = new PaymentBook();
        payments.add(new Payment("service", "m1", 10_000, PaymentMethod.CARD, DAY1,
                "서비스", List.of("r1"), List.of(1), PaymentKind.SERVICE));
        payments.add(new Payment("charge", "m1", 20_000, PaymentMethod.CARD, DAY1,
                "포인트 충전", List.of(), List.of(), PaymentKind.POINT_CHARGE));

        SalesReport report = service(payments).report(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 20));

        assertEquals(1, report.paymentCount());
        assertEquals(10_000, report.revenueWon());
        assertEquals(2, report.drinks().getFirst().quantity());
    }

    @Test
    void fullyRefundedPaymentIsNotCountedAsDrinkSale() {
        PaymentBook payments = new PaymentBook();
        payments.add(new Payment("p1", "m1", 7_000, PaymentMethod.CARD, DAY1,
                "음료", List.of(), List.of(1)));
        payments.addRefund(new Refund("f1", "p1", 7_000, DAY1.plusSeconds(60), "전액 환불"));

        SalesReport report = service(payments).report(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 20));

        assertEquals(7_000, report.revenueWon());
        assertEquals(7_000, report.refundWon());
        assertEquals(0, report.netRevenueWon());
        assertEquals(0, report.drinks().size());
    }

    @Test
    void dateRangeFiltersPayments() {
        PaymentBook payments = new PaymentBook();
        payments.add(new Payment("p1", "m1", 10_000, PaymentMethod.CARD, DAY1,
                "1일차", List.of("r1"), List.of(1)));
        payments.add(new Payment("p2", "m1", 5_000, PaymentMethod.CASH, DAY2,
                "2일차", List.of("r2"), List.of(2)));

        SalesReport report = service(payments).report(LocalDate.of(2026, 11, 21), LocalDate.of(2026, 11, 21));

        assertEquals(1, report.paymentCount());
        assertEquals(5_000, report.revenueWon());
        assertEquals(1, report.daily().size());
        assertEquals(LocalDate.of(2026, 11, 21), report.daily().getFirst().date());
    }

    @Test
    void emptyRangeReturnsZeroes() {
        SalesReport report = service(new PaymentBook()).report(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 21));

        assertEquals(0, report.paymentCount());
        assertEquals(0, report.revenueWon());
        assertEquals(0, report.refundWon());
        assertEquals(0, report.netRevenueWon());
        assertEquals(2, report.daily().size());
        assertEquals(0, report.drinks().size());
    }

    @Test
    void acceptsACompositeSeatScopeForUtilization() {
        Seat first = SeatFactories.open().createSeat(1, 1, 1);
        Seat second = SeatFactories.open().createSeat(2, 1, 1);
        SalesService scoped = new SalesService(new PaymentBook(), new OrderBook(), new ReservationBook(),
                Building.from(List.of(first, second)), SEOUL);

        SalesReport report = scoped.report(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 20));

        assertEquals(1, report.daily().size());
        assertEquals(0, report.daily().getFirst().utilizationPercent());
    }

    @Test
    void checkedOutReservationsRemainInHistoricalUtilization() {
        ReservationHistoryBook history = new ReservationHistoryBook(List.of(
                new ReservationHistoryEntry("h1", "m1", "1F/A/1",
                        new TimeRange(DAY1, DAY1.plusSeconds(7_200)), 3_000, "시간제",
                        ReservationAction.CHECKED_OUT, DAY1.plusSeconds(8_000), "r1")));
        Seat first = SeatFactories.open().createSeat(1, 1, 1);
        Seat second = SeatFactories.open().createSeat(2, 1, 1);
        SalesService scoped = new SalesService(new PaymentBook(), new OrderBook(),
                new ReservationBook(), history, List.of(first, second), SEOUL);

        SalesReport report = scoped.report(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 20));

        assertEquals(1, report.daily().getFirst().reservationCount());
        assertTrue(report.daily().getFirst().utilizationPercent() > 0);
    }

    @Test
    void rejectsReversedDateRange() {
        assertThrows(IllegalArgumentException.class,
                () -> service(new PaymentBook()).report(LocalDate.of(2026, 11, 21), LocalDate.of(2026, 11, 20)));
    }

    private static SalesService service(PaymentBook payments) {
        OrderBook orders = new OrderBook(List.of(
                new Order(1, "m1", "회원", Drink.LATTE, 2),
                new Order(2, "m1", "회원", Drink.AMERICANO, 1)));
        ReservationBook reservations = new ReservationBook(List.of(
                new Reservation("m1", "1F/A/1", new TimeRange(DAY1, DAY1.plusSeconds(7_200)),
                        new Charge("HOURLY", "시간제", 3_000), "r1"),
                new Reservation("m1", "1F/A/2", new TimeRange(DAY2, DAY2.plusSeconds(3_600)),
                        new Charge("HOURLY", "시간제", 2_000), "r2")));
        Seat first = SeatFactories.open().createSeat(1, 1, 1);
        Seat second = SeatFactories.open().createSeat(2, 1, 1);
        return new SalesService(payments, orders, reservations, List.of(first, second), SEOUL);
    }
}
