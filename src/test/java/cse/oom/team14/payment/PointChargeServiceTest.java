package cse.oom.team14.payment;

import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PointChargeServiceTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Instant NOW = Instant.parse("2026-11-22T01:00:00Z");

    private final MemberRegistry members = new MemberRegistry();
    private final Member member = Member.registered("m1", "회원", "010-0000-0000",
            "member-password".toCharArray());
    private final PaymentBook payments = new PaymentBook();
    private final CommandManager commands = new CommandManager();
    private PaymentService paymentService;
    private PointChargeService service;
    private Member admin;

    @BeforeEach
    void setUp() {
        members.register(member);
        admin = members.bootstrapAdministrator("admin", "admin-password".toCharArray()).orElseThrow();
        BillCalculator bills = new BillCalculator(new ReservationBook(), new ReservationHistoryBook(),
                new OrderBook(), payments, SEOUL);
        paymentService = new PaymentService(bills, payments, members, commands, Clock.fixed(NOW, SEOUL),
                List.of(new CardPaymentProcessor(), new CashPaymentProcessor(), new PointPaymentProcessor()));
        service = new PointChargeService(paymentService, commands);
    }

    @Test
    void cardChargeAddsPointsAndRecordsPointChargePayment() {
        Payment payment = service.purchase(member, 10_000, PaymentMethod.CARD);

        assertEquals(20_000, member.getPointBalanceWon());
        assertEquals(10_000, payment.amountWon());
        assertEquals(PaymentKind.POINT_CHARGE, payment.kind());
        assertEquals(PaymentMethod.CARD, payment.method());
        assertEquals(1, payments.payments().size());
    }

    @Test
    void pointMethodCannotBuyPoints() {
        assertThrows(IllegalArgumentException.class,
                () -> service.purchase(member, 10_000, PaymentMethod.POINT));
        assertEquals(10_000, member.getPointBalanceWon());
        assertTrue(payments.payments().isEmpty());
    }

    @Test
    void pointChargeRefundDeductsPointsAndRespectsRemainingAmount() {
        Payment payment = service.purchase(member, 10_000, PaymentMethod.CASH, 10_000);

        paymentService.refund(admin, payment, 4_000, "부분 취소");
        assertEquals(16_000, member.getPointBalanceWon());
        assertEquals(6_000, paymentService.refundableWon(payment));

        paymentService.refund(admin, payment, 6_000, "잔액 취소");
        assertEquals(10_000, member.getPointBalanceWon());
        assertEquals(0, paymentService.refundableWon(payment));
        assertThrows(IllegalStateException.class,
                () -> paymentService.refund(admin, payment, 1_000, "초과 취소"));
    }
}
