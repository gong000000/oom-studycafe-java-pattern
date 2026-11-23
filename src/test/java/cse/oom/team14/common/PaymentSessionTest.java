package cse.oom.team14.common;

import cse.oom.team14.core.command.CommandManager;
import cse.oom.team14.core.persistence.CommitHook;
import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Drink;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.payment.BillCalculator;
import cse.oom.team14.payment.CardPaymentProcessor;
import cse.oom.team14.payment.CashPaymentProcessor;
import cse.oom.team14.payment.Payment;
import cse.oom.team14.payment.PaymentMethod;
import cse.oom.team14.payment.PaymentService;
import cse.oom.team14.payment.PointPaymentProcessor;
import cse.oom.team14.pricing.Charge;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.reservation.model.Reservation;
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

class PaymentSessionTest {
    @TempDir
    Path directory;

    @Test
    void paymentAndPointBalanceSurviveReload() throws Exception {
        ZoneId zone = ZoneId.of("Asia/Seoul");
        FileDataStore store = new FileDataStore(directory);
        CafeSession cafe = CafeSession.open(store, SeatLayout.standard());
        Member member = Member.registered("m1", "회원", "010-0000-0000", "member-password".toCharArray());
        cafe.members().register(member);
        Instant start = Instant.now().plusSeconds(3_600);
        cafe.reservations().put(new Reservation("m1", "1F/A/1", new TimeRange(start, start.plusSeconds(7_200)),
                new Charge("HOURLY", "시간제", 3_000)));
        Order order = new Order(1, "m1", "회원", Drink.LATTE, 2);
        cafe.orders().add(order);
        CommandManager commands = CommandManager.withCommit(() -> phase -> {
            try {
                cafe.save();
            } catch (IOException ex) {
                throw new CommitHook.SaveFailure("저장 실패", ex);
            }
            return CommitHook.PostCommit.NOOP;
        });
        BillCalculator bills = new BillCalculator(cafe.reservations(), cafe.reservationHistory(),
                cafe.orders(), cafe.paymentBook(), zone);
        PaymentService service = new PaymentService(bills, cafe.paymentBook(), cafe.members(), commands,
                Clock.fixed(start, zone),
                List.of(new CardPaymentProcessor(), new CashPaymentProcessor(), new PointPaymentProcessor()));

        Payment payment = service.pay(member, PaymentMethod.POINT);
        assertEquals(0, member.getPointBalanceWon());
        assertEquals(1, payment.orderIds().size());

        CafeSession restored = CafeSession.open(new FileDataStore(directory), SeatLayout.standard());
        assertEquals(1, restored.paymentBook().payments().size());
        assertEquals(payment.id(), restored.paymentBook().payments().getFirst().id());
        assertEquals(0, restored.members().find("m1").orElseThrow().getPointBalanceWon());
    }
}
