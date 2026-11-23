package cse.oom.team14.common;

import cse.oom.team14.booking.BookingService;
import cse.oom.team14.booking.ReservationLocks;
import cse.oom.team14.booking.ReservationPolicy;
import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.payment.BillCalculator;
import cse.oom.team14.payment.CardPaymentProcessor;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.pricing.HourlyStrategy;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.StandardPriceList;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.reservation.model.ReservationAction;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.model.SeatLayout;
import cse.oom.team14.seat.state.SeatStatus;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CheckoutPaymentSessionTest {
    private static final Instant START = Instant.parse("2026-11-23T01:00:00Z");
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final Clock CLOCK = Clock.fixed(START, ZONE);
    private static final TicketSelection TICKET = new TicketSelection.SingleUse(2);

    @TempDir
    Path directory;

    @Test
    void unpaidCheckoutSurvivesReloadAndCanBePaidOnce() {
        Fixture original = new Fixture(directory);
        Reservation reservation = original.booking.reserve("m1", original.seat, 2, TICKET);
        original.booking.checkIn("m1", original.seat);
        Order drink = new Order(1, "m1", "회원", Drink.LATTE);
        original.cafe.orders().add(drink);
        original.booking.checkOut("m1", original.seat);

        assertTrue(original.cafe.reservations().all().isEmpty());
        assertEquals(3_000, original.payments.bill(original.member).seatFeeWon());
        assertEquals(drink.getPrice(), original.payments.bill(original.member).drinkFeeWon());
        assertEquals(List.of(reservation.id()), original.payments.bill(original.member).reservationIds());

        Fixture restored = new Fixture(directory);
        assertEquals(3_000, restored.payments.bill(restored.member).seatFeeWon());
        Payment payment = restored.payments.pay(restored.member, PaymentMethod.CARD);
        assertEquals(3_000 + drink.getPrice(), payment.amountWon());
        assertEquals(List.of(reservation.id()), payment.reservationIds());
        assertEquals(List.of(drink.getOrderId()), payment.orderIds());
        assertTrue(restored.payments.bill(restored.member).isEmpty());
        assertThrows(IllegalStateException.class,
                () -> restored.payments.pay(restored.member, PaymentMethod.CARD));

        Fixture paid = new Fixture(directory);
        assertTrue(paid.payments.bill(paid.member).isEmpty());
        assertEquals(1, paid.cafe.paymentBook().payments().size());
    }

    @Test
    void prepaidCheckoutDoesNotChargeTheReservationAgain() {
        Fixture fixture = new Fixture(directory);
        Reservation reservation = fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        Payment payment = fixture.payments.pay(fixture.member, PaymentMethod.CARD);
        fixture.booking.checkIn("m1", fixture.seat);
        fixture.booking.checkOut("m1", fixture.seat);

        assertEquals(List.of(reservation.id()), payment.reservationIds());
        assertTrue(fixture.payments.bill(fixture.member).isEmpty());
        Fixture restored = new Fixture(directory);
        assertTrue(restored.payments.bill(restored.member).isEmpty());
        assertEquals(1, restored.cafe.paymentBook().payments().size());
    }

    @Test
    void undoAndRedoCheckoutKeepOneUnpaidCharge() {
        Fixture fixture = new Fixture(directory);
        Reservation reservation = fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        fixture.booking.checkIn("m1", fixture.seat);
        fixture.booking.checkOut("m1", fixture.seat);
        assertEquals(3_000, fixture.payments.bill(fixture.member).seatFeeWon());

        fixture.commands.undo();
        assertEquals(SeatStatus.OCCUPIED, fixture.seat.getStatus());
        assertEquals(List.of(reservation), fixture.cafe.reservations().all());
        assertEquals(3_000, fixture.payments.bill(fixture.member).seatFeeWon());

        fixture.commands.redo();
        assertEquals(SeatStatus.CLEANING, fixture.seat.getStatus());
        assertTrue(fixture.cafe.reservations().all().isEmpty());
        assertEquals(List.of(reservation.id()), fixture.payments.bill(fixture.member).reservationIds());
        assertEquals(3_000, fixture.payments.bill(fixture.member).seatFeeWon());
    }

    @Test
    void canceledReservationsAreNotBilledFromHistory() {
        Fixture fixture = new Fixture(directory);
        fixture.booking.reserve("m1", fixture.seat,
                new TimeRange(START.plusSeconds(3_600), START.plusSeconds(10_800)), TICKET);
        fixture.booking.cancel("m1", fixture.seat);

        assertTrue(fixture.cafe.reservationHistory().all().stream()
                .anyMatch(entry -> entry.action() == ReservationAction.CANCELED));
        assertTrue(fixture.payments.bill(fixture.member).isEmpty());
        Fixture restored = new Fixture(directory);
        assertTrue(restored.payments.bill(restored.member).isEmpty());
    }

    @Test
    void reusingSeatRetainsEachUnpaidReservationForItsMember() {
        Fixture fixture = new Fixture(directory);
        Reservation first = fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        fixture.booking.checkIn("m1", fixture.seat);
        fixture.booking.checkOut("m1", fixture.seat);
        fixture.booking.clean(fixture.seat);
        Reservation second = fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        fixture.booking.checkIn("m1", fixture.seat);
        fixture.booking.checkOut("m1", fixture.seat);
        fixture.booking.clean(fixture.seat);
        Member other = Member.registered("m2", "다른 회원", "010-1111-1111",
                "other-password".toCharArray());
        fixture.cafe.members().register(other);
        Reservation third = fixture.booking.reserve("m2", fixture.seat, 2, TICKET);

        assertEquals(6_000, fixture.payments.bill(fixture.member).seatFeeWon());
        assertEquals(2, fixture.payments.bill(fixture.member).reservationIds().size());
        assertTrue(fixture.payments.bill(fixture.member).reservationIds()
                .containsAll(List.of(first.id(), second.id())));
        assertEquals(List.of(third.id()), fixture.payments.bill(other).reservationIds());
        assertEquals(3_000, fixture.payments.pay(other, PaymentMethod.CARD).amountWon());
        assertEquals(6_000, fixture.payments.bill(fixture.member).seatFeeWon());
    }

    @Test
    void failedCheckoutSaveRestoresActiveReservationAndCharge() {
        Fixture fixture = new Fixture(directory);
        Reservation reservation = fixture.booking.reserve("m1", fixture.seat, 2, TICKET);
        fixture.booking.checkIn("m1", fixture.seat);
        fixture.rejectSave = true;

        assertThrows(CommitHook.SaveFailure.class,
                () -> fixture.booking.checkOut("m1", fixture.seat));
        assertEquals(SeatStatus.OCCUPIED, fixture.seat.getStatus());
        assertEquals(List.of(reservation), fixture.cafe.reservations().all());
        assertTrue(fixture.cafe.reservationHistory().all().stream()
                .noneMatch(entry -> entry.action() == ReservationAction.CHECKED_OUT));
        assertEquals(3_000, fixture.payments.bill(fixture.member).seatFeeWon());
        Fixture restored = new Fixture(directory);
        assertEquals(SeatStatus.OCCUPIED, restored.seat.getStatus());
        assertEquals(3_000, restored.payments.bill(restored.member).seatFeeWon());

        fixture.rejectSave = false;
        fixture.booking.checkOut("m1", fixture.seat);
        assertEquals(List.of(reservation.id()), fixture.payments.bill(fixture.member).reservationIds());
    }

    private static final class Fixture {
        final CafeSession cafe;
        final Member member;
        final Seat seat;
        final CommandManager commands;
        final BookingService booking;
        final PaymentService payments;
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
            PricingService pricing = new PricingService(List.of(new HourlyStrategy(StandardPriceList.standard())));
            booking = new BookingService(pricing, commands, cafe.reservations(), CLOCK,
                    new ReservationPolicy(cafe.reservations(), CLOCK), cafe.periodPassBook(),
                    new ReservationLocks(), cafe.reservationHistory());
            BillCalculator bills = new BillCalculator(cafe.reservations(), cafe.reservationHistory(),
                    cafe.orders(), cafe.paymentBook(), ZONE);
            payments = new PaymentService(bills, cafe.paymentBook(), cafe.members(), commands, CLOCK,
                    List.of(new CardPaymentProcessor()));
        }
    }
}
