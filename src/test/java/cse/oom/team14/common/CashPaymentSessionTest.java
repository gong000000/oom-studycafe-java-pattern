package cse.oom.team14.common;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.ReservationLocks;
import cse.oom.team14.booking.ReservationPolicy;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.pass.PeriodPass;
import cse.oom.team14.pass.PeriodPassService;
import cse.oom.team14.payment.BillCalculator;
import cse.oom.team14.payment.CardPaymentProcessor;
import cse.oom.team14.payment.CashPaymentProcessor;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentKind;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.PaymentRequest;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.payment.PointChargeService;
import cse.oom.team14.payment.PointPaymentProcessor;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CashPaymentSessionTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-23T01:00:00Z"), ZONE);
    private static final TicketSelection TICKET = new TicketSelection.SingleUse(2);

    @TempDir
    Path directory;

    @Test
    void insufficientCashKeepsCheckedOutSeatUnpaid() {
        Fixture fixture = new Fixture(directory);
        fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        fixture.booking.checkIn("m1", fixture.seat);
        fixture.booking.checkOut("m1", fixture.seat);
        int historySize = fixture.commands.size();

        assertThrows(IllegalArgumentException.class,
                () -> fixture.payments.pay(fixture.member, PaymentMethod.CASH, -1));
        for (long received : new long[]{0, 2_999}) {
            assertThrows(IllegalStateException.class,
                    () -> fixture.payments.pay(fixture.member, PaymentMethod.CASH, received));
            assertTrue(fixture.cafe.paymentBook().payments().isEmpty());
            assertEquals(3_000, fixture.payments.bill(fixture.member).seatFeeWon());
            assertEquals(10_000, fixture.member.getPointBalanceWon());
            assertEquals(historySize, fixture.commands.size());
        }
        Fixture restored = new Fixture(directory);
        assertEquals(3_000, restored.payments.bill(restored.member).seatFeeWon());
        assertTrue(restored.cafe.paymentBook().payments().isEmpty());
        assertThrows(IllegalStateException.class,
                () -> new CashPaymentProcessor().pay(restored.member, new PaymentRequest(3_000, 0)));
    }

    @Test
    void exactAndExcessCashRecordOnlyTheChargeAndSurviveReload() {
        for (long received : new long[]{3_000, 5_000}) {
            Path paymentDirectory = directory.resolve("cash-" + received);
            Fixture fixture = new Fixture(paymentDirectory);
            fixture.booking.reserve("m1", fixture.seat, 2, TICKET);

            Payment payment = fixture.payments.pay(fixture.member, PaymentMethod.CASH, received);

            assertEquals(3_000, payment.amountWon());
            assertEquals(PaymentMethod.CASH, payment.method());
            assertTrue(fixture.payments.bill(fixture.member).isEmpty());
            assertEquals(10_000, fixture.member.getPointBalanceWon());
            Fixture restored = new Fixture(paymentDirectory);
            assertEquals(List.of(payment), restored.cafe.paymentBook().payments());
            assertTrue(restored.payments.bill(restored.member).isEmpty());
        }
    }

    @Test
    void insufficientCashDoesNotRegisterAPass() {
        Fixture fixture = new Fixture(directory);

        assertThrows(IllegalStateException.class,
                () -> fixture.passes.purchase(fixture.member, 4, PaymentMethod.CASH, 119_999));
        assertThrows(IllegalStateException.class,
                () -> fixture.passes.purchase(fixture.member, 4, PaymentMethod.CASH));

        assertTrue(fixture.cafe.periodPassBook().passes().isEmpty());
        assertTrue(fixture.cafe.paymentBook().payments().isEmpty());
        assertEquals(10_000, fixture.member.getPointBalanceWon());
        assertFalse(fixture.commands.canUndo());
    }

    @Test
    void insufficientCashDoesNotAddPoints() {
        Fixture fixture = new Fixture(directory);

        assertThrows(IllegalStateException.class,
                () -> fixture.points.purchase(fixture.member, 10_000, PaymentMethod.CASH, 9_999));
        assertThrows(IllegalStateException.class,
                () -> fixture.points.purchase(fixture.member, 10_000, PaymentMethod.CASH));

        assertEquals(10_000, fixture.member.getPointBalanceWon());
        assertTrue(fixture.cafe.paymentBook().payments().isEmpty());
        assertFalse(fixture.commands.canUndo());
    }

    @Test
    void cashPassPurchaseSavesThePassAndItsActualPrice() {
        Fixture fixture = new Fixture(directory);

        PeriodPass pass = fixture.passes.purchase(fixture.member, 4, PaymentMethod.CASH, 150_000);

        Fixture restored = new Fixture(directory);
        assertEquals(pass, restored.cafe.periodPassBook().require(pass.id()));
        Payment payment = restored.cafe.paymentBook().payments().getFirst();
        assertEquals(120_000, payment.amountWon());
        assertEquals(PaymentKind.PASS, payment.kind());
        assertEquals(10_000, restored.member.getPointBalanceWon());
    }

    @Test
    void cashPointPurchaseSavesOnlyPurchasedPoints() {
        Fixture fixture = new Fixture(directory);

        Payment payment = fixture.points.purchase(fixture.member, 10_000, PaymentMethod.CASH, 20_000);

        Fixture restored = new Fixture(directory);
        assertEquals(10_000, payment.amountWon());
        assertEquals(PaymentKind.POINT_CHARGE, payment.kind());
        assertEquals(20_000, restored.member.getPointBalanceWon());
        assertEquals(List.of(payment), restored.cafe.paymentBook().payments());
    }

    @Test
    void cashPaymentUndoAndRedoReuseTheOriginalReceivedAmount() {
        Fixture fixture = new Fixture(directory);
        fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        Payment payment = fixture.payments.pay(fixture.member, PaymentMethod.CASH, 5_000);

        fixture.commands.undo();
        assertEquals(3_000, fixture.payments.bill(fixture.member).totalWon());
        assertTrue(fixture.cafe.paymentBook().payments().isEmpty());
        fixture.commands.redo();
        assertTrue(fixture.payments.bill(fixture.member).isEmpty());
        assertEquals(List.of(payment), fixture.cafe.paymentBook().payments());
        assertEquals(10_000, fixture.member.getPointBalanceWon());
    }

    @Test
    void cashRefundUndoAndRedoDoNotRequireAnotherCashInput() {
        Fixture fixture = new Fixture(directory);
        Member admin = fixture.cafe.members()
                .bootstrapAdministrator("admin", "admin-password".toCharArray()).orElseThrow();
        fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        Payment payment = fixture.payments.pay(fixture.member, PaymentMethod.CASH, 3_000);
        fixture.payments.refund(admin, payment, 1_000, "현금 부분 환불");

        fixture.commands.undo();
        assertTrue(fixture.cafe.paymentBook().refunds().isEmpty());
        assertEquals(3_000, fixture.payments.refundableWon(payment));
        fixture.commands.redo();
        assertEquals(1, fixture.cafe.paymentBook().refunds().size());
        assertEquals(2_000, fixture.payments.refundableWon(payment));
        assertEquals(10_000, fixture.member.getPointBalanceWon());
    }

    @Test
    void failedCashPaymentSaveLeavesTheChargeUnpaid() {
        Fixture fixture = new Fixture(directory);
        fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        fixture.rejectSave = true;

        assertThrows(CommitHook.SaveFailure.class,
                () -> fixture.payments.pay(fixture.member, PaymentMethod.CASH, 5_000));
        assertTrue(fixture.cafe.paymentBook().payments().isEmpty());
        assertEquals(3_000, fixture.payments.bill(fixture.member).totalWon());
        Fixture restored = new Fixture(directory);
        assertTrue(restored.cafe.paymentBook().payments().isEmpty());
        assertEquals(3_000, restored.payments.bill(restored.member).totalWon());

        fixture.rejectSave = false;
        assertEquals(3_000, fixture.payments.pay(fixture.member, PaymentMethod.CASH, 5_000).amountWon());
    }

    @Test
    void failedCashPaymentUndoRestoresThePaymentWithoutNewTender() {
        Fixture fixture = new Fixture(directory);
        fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        Payment payment = fixture.payments.pay(fixture.member, PaymentMethod.CASH, 5_000);
        fixture.rejectSave = true;

        assertThrows(CommitHook.SaveFailure.class, fixture.commands::undo);
        assertEquals(List.of(payment), fixture.cafe.paymentBook().payments());
        assertTrue(fixture.payments.bill(fixture.member).isEmpty());
        Fixture restored = new Fixture(directory);
        assertEquals(List.of(payment), restored.cafe.paymentBook().payments());

        fixture.rejectSave = false;
        fixture.commands.undo();
        assertEquals(3_000, fixture.payments.bill(fixture.member).totalWon());
    }

    private static final class Fixture {
        final CafeSession cafe;
        final Member member;
        final Seat seat;
        final CommandManager commands;
        final BookingService booking;
        final PaymentService payments;
        final PeriodPassService passes;
        final PointChargeService points;
        boolean rejectSave;

        Fixture(Path directory) {
            cafe = CafeSession.open(new FileDataStore(directory), SeatLayout.standard());
            member = cafe.members().find("m1").orElseGet(() -> {
                Member registered = Member.registered("m1", "회원", "010-0000-0000",
                        "member-password".toCharArray());
                cafe.members().register(registered);
                return registered;
            });
            seat = cafe.seats().getFirst();
            commands = CommandManager.withCommit(() -> phase -> {
                try {
                    if (rejectSave) throw new IOException("test write failure");
                    cafe.save();
                } catch (IOException ex) {
                    throw new CommitHook.SaveFailure("저장 실패", ex);
                }
                return CommitHook.PostCommit.NOOP;
            });
            var prices = StandardPriceList.standard();
            booking = new BookingService(new PricingService(List.of(new HourlyStrategy(prices))),
                    commands, cafe.reservations(), CLOCK, new ReservationPolicy(cafe.reservations(), CLOCK),
                    cafe.periodPassBook(), new ReservationLocks(), cafe.reservationHistory());
            BillCalculator bills = new BillCalculator(cafe.reservations(), cafe.reservationHistory(),
                    cafe.orders(), cafe.paymentBook(), ZONE);
            payments = new PaymentService(bills, cafe.paymentBook(), cafe.members(), commands, CLOCK,
                    List.of(new CardPaymentProcessor(), new CashPaymentProcessor(), new PointPaymentProcessor()));
            passes = new PeriodPassService(cafe.periodPassBook(), payments, prices, commands, CLOCK);
            points = new PointChargeService(payments, commands);
        }
    }
}
