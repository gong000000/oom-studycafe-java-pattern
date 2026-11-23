package cse.oom.team14.pass;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.ReservationLocks;
import cse.oom.team14.booking.ReservationPolicy;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.member.model.MemberRegistry;
import cse.oom.team14.order.model.OrderBook;
import cse.oom.team14.pass.PeriodPass;
import cse.oom.team14.payment.BillCalculator;
import cse.oom.team14.payment.CardPaymentProcessor;
import cse.oom.team14.payment.CashPaymentProcessor;
import cse.oom.team14.payment.PaymentBook;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.payment.PointPaymentProcessor;
import cse.oom.team14.pricing.PassRedemptionStrategy;
import cse.oom.team14.pricing.PricingIds;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.ReservationBook;
import cse.oom.team14.reservation.model.ReservationHistoryBook;
import cse.oom.team14.seat.model.Seat;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import cse.oom.team14.seat.model.SeatFactories;

class PeriodPassServiceTest {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final Instant NOW = Instant.parse("2026-11-22T01:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, SEOUL);

    private final MemberRegistry members = new MemberRegistry();
    private final Member member = Member.registered("m1", "회원", "010-0000-0000",
            "member-password".toCharArray());
    private final ReservationBook reservations = new ReservationBook();
    private final ReservationHistoryBook history = new ReservationHistoryBook();
    private final OrderBook orders = new OrderBook();
    private final PaymentBook payments = new PaymentBook();
    private final PeriodPassBook passBook = new PeriodPassBook();
    private final CommandManager commands = new CommandManager();
    private PaymentService paymentService;
    private PeriodPassService passService;
    private BookingService booking;

    @BeforeEach
    void setUp() {
        members.register(member);
        BillCalculator bills = new BillCalculator(reservations, history, orders, payments, SEOUL);
        paymentService = new PaymentService(bills, payments, members, commands, CLOCK,
                List.of(new CardPaymentProcessor(), new CashPaymentProcessor(), new PointPaymentProcessor()));
        passService = new PeriodPassService(passBook, paymentService, StandardPriceList.standard(), commands, CLOCK);
        booking = new BookingService(request -> {
            if (request.selection() instanceof TicketSelection.PassRedemption) {
                return PricingQuote.of(PricingIds.PASS_REDEMPTION, PassRedemptionStrategy.DISPLAY_NAME, 0, request);
            }
            return PricingQuote.of("HOURLY", "시간제", 3_000, request);
        }, commands, reservations, CLOCK, new ReservationPolicy(reservations, CLOCK), passBook,
                new ReservationLocks(), history);
    }

    @Test
    void purchaseRegistersPassAndPayment() {
        PeriodPass pass = passService.purchase(member, 4, PaymentMethod.CARD);

        assertEquals(120_000, pass.priceWon());
        assertEquals(28, pass.remainingUses());
        assertEquals(1, passBook.passes().size());
        assertEquals(1, payments.payments().size());
        assertEquals(PaymentMethod.CARD, payments.payments().getFirst().method());
        assertEquals(cse.oom.team14.payment.PaymentKind.PASS, payments.payments().getFirst().kind());
        assertEquals(pass.id(), passBook.require(pass.id()).id());
    }

    @Test
    void pointPurchaseDeductsPointsAndInsufficientPointsDoesNotRegisterPass() {
        assertThrows(IllegalStateException.class, () -> passService.purchase(member, 4, PaymentMethod.POINT));
        assertTrue(passBook.passes().isEmpty());
        assertTrue(payments.payments().isEmpty());

        member.addPointsWon(120_000);
        PeriodPass pass = passService.purchase(member, 4, PaymentMethod.POINT);

        assertEquals(10_000, member.getPointBalanceWon());
        assertEquals(PaymentMethod.POINT, payments.payments().getFirst().method());
        assertEquals(28, pass.remainingUses());
    }

    @Test
    void reservationUsesOnePassUseAndCancelRestoresIt() {
        PeriodPass pass = passService.purchase(member, 4, PaymentMethod.CARD);
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
        TimeRange period = new TimeRange(NOW.plusSeconds(3_600), NOW.plusSeconds(10_800));
        TicketSelection.PeriodPass selection = new TicketSelection.PeriodPass(pass.id(), 4, period);

        booking.reserve("m1", seat, period, selection);

        assertEquals(27, passBook.require(pass.id()).remainingUses());
        assertEquals(1, passBook.usages().size());
        assertEquals(0, reservations.find(seat.getSeatKey()).orElseThrow().seatFeeWon());
        assertEquals(1, payments.payments().size());

        booking.cancel("m1", seat);

        assertEquals(28, passBook.require(pass.id()).remainingUses());
        assertTrue(passBook.usages().isEmpty());
        assertTrue(reservations.find(seat.getSeatKey()).isEmpty());
    }

    @Test
    void reservationWithoutPassIsRejected() {
        Seat seat = SeatFactories.open().createSeat(1, 1, 1);
        TimeRange period = new TimeRange(NOW.plusSeconds(3_600), NOW.plusSeconds(10_800));
        TicketSelection.PeriodPass selection = new TicketSelection.PeriodPass("missing", 4, period);

        assertThrows(IllegalStateException.class, () -> booking.reserve("m1", seat, period, selection));
        assertTrue(reservations.find(seat.getSeatKey()).isEmpty());
        assertTrue(seat.isEmpty());
    }

    @Test
    void resetSeatsRestoresEveryPassUsage() {
        PeriodPass pass = passService.purchase(member, 4, PaymentMethod.CARD);
        Seat first = SeatFactories.open().createSeat(1, 1, 1);
        Seat second = SeatFactories.open().createSeat(2, 1, 1);
        TimeRange period = new TimeRange(NOW.plusSeconds(3_600), NOW.plusSeconds(10_800));
        booking.reserve("m1", first, period, new TicketSelection.PeriodPass(pass.id(), 4, period));
        booking.reserve("m1", second, period, new TicketSelection.PeriodPass(pass.id(), 4, period));
        assertEquals(26, passBook.require(pass.id()).remainingUses());

        booking.resetSeats(List.of(first, second));

        assertEquals(28, passBook.require(pass.id()).remainingUses());
        assertTrue(passBook.usages().isEmpty());
        assertEquals(0, reservations.all().size());
    }
}
