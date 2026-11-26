package cse.oom.team14.payment;

import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationAction;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.reservation.model.ReservationHistoryEntry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaymentServiceTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Instant START = Instant.parse("2026-11-22T01:00:00Z");

    private final MemberRegistry members = new MemberRegistry();
    private final Member member = Member.registered("m1", "회원", "010-0000-0000",
            "member-password".toCharArray());
    private final ReservationBook reservations = new ReservationBook();
    private final ReservationHistoryBook history = new ReservationHistoryBook();
    private final OrderBook orders = new OrderBook();
    private final PaymentBook payments = new PaymentBook();
    private final CommandManager commands = new CommandManager();
    private PaymentService service;
    private Member admin;

    @BeforeEach
    void setUp() {
        members.register(member);
        admin = members.bootstrapAdministrator("admin", "admin-password".toCharArray()).orElseThrow();
        reservations.put(new Reservation("m1", "1F/A/1",
                new TimeRange(START, START.plusSeconds(7_200)), new Charge("HOURLY", "시간제", 3_000)));
        orders.add(new Order(1, "m1", "회원", Drink.LATTE, 2));
        BillCalculator bills = new BillCalculator(reservations, history, orders, payments, SEOUL);
        service = new PaymentService(bills, payments, members, commands, Clock.fixed(START, SEOUL),
                List.of(new CardPaymentProcessor(), new CashPaymentProcessor(), new PointPaymentProcessor()));
    }

    @Test
    void billCombinesUnpaidReservationAndDrinks() {
        Bill bill = service.bill(member);

        assertEquals(10_000, bill.totalWon());
        assertEquals(3_000, bill.seatFeeWon());
        assertEquals(7_000, bill.drinkFeeWon());
        assertEquals(2, bill.lines().size());
        assertTrue(service.bill(admin).isEmpty());
    }

    @Test
    void cashPaymentRequiresReceivedAmount() {
        assertThrows(IllegalStateException.class, () -> service.pay(member, PaymentMethod.CASH));
        assertTrue(payments.payments().isEmpty());
        assertEquals(10_000, service.bill(member).totalWon());
        assertEquals(10_000, member.getPointBalanceWon());
    }

    @Test
    void completedHistoryDoesNotDuplicateAnActiveReservation() {
        Reservation reservation = reservations.all().getFirst();
        history.add(new ReservationHistoryEntry("checkout-1", member.getMemberId(), reservation.seatKey(),
                reservation.period(), reservation.seatFeeWon(), reservation.policyName(),
                ReservationAction.CHECKED_OUT, START.plusSeconds(7_200), reservation.id()));
        history.add(new ReservationHistoryEntry("checkout-2", member.getMemberId(), reservation.seatKey(),
                reservation.period(), reservation.seatFeeWon(), reservation.policyName(),
                ReservationAction.CHECKED_OUT, START.plusSeconds(7_201), reservation.id()));

        assertEquals(List.of(reservation.id()), service.bill(member).reservationIds());
        assertEquals(3_000, service.bill(member).seatFeeWon());
        reservations.clear();
        assertEquals(List.of(reservation.id()), service.bill(member).reservationIds());
        assertEquals(3_000, service.bill(member).seatFeeWon());
    }

    @Test
    void unlinkedHistoryAndFreePassUsageAreNotRebilled() {
        TimeRange period = new TimeRange(START, START.plusSeconds(7_200));
        history.add(new ReservationHistoryEntry("unlinked", member.getMemberId(), "1F/A/1", period,
                3_000, "시간제", ReservationAction.CHECKED_OUT, START.plusSeconds(7_200), null));
        history.add(new ReservationHistoryEntry("free-pass", member.getMemberId(), "1F/A/1", period,
                0, "정액권 사용", ReservationAction.CHECKED_OUT, START.plusSeconds(7_200), "pass-use"));
        reservations.clear();

        assertEquals(0, service.bill(member).seatFeeWon());
        assertTrue(service.bill(member).reservationIds().isEmpty());
        assertEquals(7_000, service.bill(member).drinkFeeWon());
    }

    @Test
    void cardPaymentCoversItemsWithoutChangingPoints() {
        Payment payment = service.pay(member, PaymentMethod.CARD);

        assertEquals(10_000, payment.amountWon());
        assertEquals(PaymentMethod.CARD, payment.method());
        assertEquals(10_000, member.getPointBalanceWon());
        assertTrue(service.bill(member).isEmpty());
        assertEquals(1, service.paymentsFor(member).size());
        assertTrue(payments.coversReservation(payment.reservationIds().getFirst()));
        assertTrue(payments.coversOrder(1));
    }

    @Test
    void cannotPayAnotherMembersBill() {
        Bill other = new Bill("other", List.of(new BillLine(BillItemType.DRINK, "1", "음료", 1_000)));

        assertThrows(IllegalArgumentException.class,
                () -> service.preparePayment(member, PaymentMethod.CARD, other, PaymentKind.SERVICE, 0));
        assertTrue(payments.payments().isEmpty());
    }

    @Test
    void refundUsesTheStoredPaymentMethod() {
        Payment stored = service.pay(member, PaymentMethod.CARD);
        Payment forged = new Payment(stored.id(), "other", 1, PaymentMethod.POINT, START,
                "위조 결제", List.of(), List.of());

        service.refund(admin, forged, 1_000, "환불");

        assertEquals(10_000, member.getPointBalanceWon());
        assertEquals(1_000, payments.refundedWon(stored.id()));
    }

    @Test
    void receiptKeepsAllPaidItemsAfterTheBillChanges() {
        Bill expected = service.bill(member);

        PaymentReceipt receipt = service.payWithReceipt(member, PaymentMethod.CARD, 0);

        assertEquals(payments.payments().getFirst(), receipt.payment());
        assertEquals(expected, receipt.bill());
        assertEquals(receipt.payment().amountWon(), receipt.bill().totalWon());
        assertEquals(START, receipt.payment().paidAt());
        assertTrue(service.bill(member).isEmpty());

        orders.add(new Order(2, "m1", "회원", Drink.LATTE, 1));
        assertEquals(3_500, service.bill(member).totalWon());
        assertEquals(expected, receipt.bill());
        assertEquals(2, receipt.bill().lines().size());
        assertThrows(UnsupportedOperationException.class, () -> receipt.bill().lines().clear());
    }

    @Test
    void receiptUsesTheSameBillAsThePaymentWithoutRecalculating() {
        Bill expected = service.bill(member);
        AtomicInteger calculations = new AtomicInteger();
        PaymentService custom = new PaymentService(payer -> {
            if (calculations.incrementAndGet() > 1) throw new AssertionError("청구서 중복 계산");
            return expected;
        }, payments, members, commands, Clock.fixed(START, SEOUL), List.of(new CardPaymentProcessor()));

        PaymentReceipt receipt = custom.payWithReceipt(member, PaymentMethod.CARD, 0);

        assertSame(expected, receipt.bill());
        assertEquals(expected.totalWon(), receipt.payment().amountWon());
        assertEquals(1, calculations.get());
    }

    @Test
    void savingFailureDoesNotReturnAReceiptOrLeaveAPayment() {
        CommandManager failing = CommandManager.withCommit(() -> phase -> {
            throw new IllegalStateException("저장 실패");
        });
        BillCalculator bills = new BillCalculator(reservations, history, orders, payments, SEOUL);
        PaymentService custom = new PaymentService(bills, payments, members, failing,
                Clock.fixed(START, SEOUL), List.of(new PointPaymentProcessor()));

        assertThrows(IllegalStateException.class,
                () -> custom.payWithReceipt(member, PaymentMethod.POINT, 0));

        assertTrue(payments.payments().isEmpty());
        assertEquals(10_000, member.getPointBalanceWon());
        assertEquals(10_000, custom.bill(member).totalWon());
    }

    @Test
    void pointPaymentDeductsPointsAndUndoRestoresThem() {
        service.pay(member, PaymentMethod.POINT);

        assertEquals(0, member.getPointBalanceWon());
        assertEquals(1, payments.payments().size());
        assertNotNull(commands.undo());
        assertEquals(10_000, member.getPointBalanceWon());
        assertTrue(payments.payments().isEmpty());
        assertEquals(10_000, service.bill(member).totalWon());
    }

    @Test
    void insufficientPointsRejectsPaymentWithoutRecordingIt() {
        reservations.clear();
        reservations.put(new Reservation("m1", "1F/A/1",
                new TimeRange(START, START.plusSeconds(7_200)), new Charge("HOURLY", "시간제", 20_000)));

        assertThrows(IllegalStateException.class, () -> service.pay(member, PaymentMethod.POINT));
        assertEquals(10_000, member.getPointBalanceWon());
        assertTrue(payments.payments().isEmpty());
        assertEquals(27_000, service.bill(member).totalWon());
    }

    @Test
    void refundRestoresPointsAndRespectsRemainingAmount() {
        Payment payment = service.pay(member, PaymentMethod.POINT);
        Refund first = service.refund(admin, payment, 4_000, "부분 환불");

        assertEquals(4_000, first.amountWon());
        assertEquals(4_000, member.getPointBalanceWon());
        assertEquals(6_000, service.refundableWon(payment));

        service.refund(admin, payment, 6_000, "잔액 환불");
        assertEquals(10_000, member.getPointBalanceWon());
        assertEquals(0, service.refundableWon(payment));
        assertThrows(IllegalStateException.class,
                () -> service.refund(admin, payment, 1_000, "초과 환불"));
    }

    @Test
    void refundUndoAndPaymentUndoWalkBackInOrder() {
        service.pay(member, PaymentMethod.POINT);
        service.refund(admin, payments.payments().getFirst(), 4_000, "부분 환불");

        assertNotNull(commands.undo());
        assertEquals(0, member.getPointBalanceWon());
        assertTrue(payments.refunds().isEmpty());
        assertEquals(10_000, service.refundableWon(payments.payments().getFirst()));

        assertNotNull(commands.undo());
        assertEquals(10_000, member.getPointBalanceWon());
        assertTrue(payments.payments().isEmpty());
    }

    @Test
    void fullyRefundedItemsCanBePaidAgain() {
        Payment first = service.pay(member, PaymentMethod.POINT);
        service.refund(admin, first, 10_000, "전액 환불");

        assertEquals(10_000, service.bill(member).totalWon());
        Payment second = service.pay(member, PaymentMethod.CARD);
        assertEquals(10_000, second.amountWon());
        assertEquals(2, service.paymentsFor(member).size());
        assertEquals(10_000, member.getPointBalanceWon());
    }

    @Test
    void onlyAdministratorCanRefund() {
        Payment payment = service.pay(member, PaymentMethod.CARD);

        assertThrows(IllegalStateException.class,
                () -> service.refund(member, payment, 1_000, "회원 환불"));
    }

    @Test
    void canceledOrderIsNotBilled() {
        orders.getOrders().getFirst().cancel();

        Bill bill = service.bill(member);

        assertEquals(3_000, bill.totalWon());
        assertEquals(1, bill.lines().size());
    }

    @Test
    void alreadyPaidItemsAreNotBilledAgain() {
        service.pay(member, PaymentMethod.CARD);

        assertTrue(service.bill(member).isEmpty());
        assertThrows(IllegalStateException.class, () -> service.pay(member, PaymentMethod.CARD));
    }

    @Test
    void refundOfCashPaymentDoesNotChangePoints() {
        Payment payment = service.pay(member, PaymentMethod.CASH, 10_000);
        service.refund(admin, payment, 10_000, "현금 환불");

        assertEquals(10_000, member.getPointBalanceWon());
        assertEquals(0, service.refundableWon(payment));
    }

    @Test
    void injectedProcessorsReplaceTheDefaultStrategies() {
        PaymentProcessor cardOnly = new CardPaymentProcessor();
        BillCalculator customBills = new BillCalculator(reservations, history, orders, payments, SEOUL);
        PaymentService custom = new PaymentService(customBills, payments, members, commands,
                Clock.fixed(START, SEOUL), List.of(cardOnly));

        assertEquals(10_000, custom.bill(member).totalWon());
        assertThrows(IllegalArgumentException.class,
                () -> custom.pay(member, PaymentMethod.POINT));
        assertThrows(IllegalArgumentException.class, () -> new PaymentService(customBills, payments, members,
                commands, Clock.fixed(START, SEOUL),
                List.of(cardOnly, new CardPaymentProcessor())));
    }
}
