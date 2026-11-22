package cse.oom.team14.payment;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaymentBookTest {
    private static final Instant PAID_AT = Instant.parse("2026-11-22T01:00:00Z");

    @Test
    void addsAndFindsPayment() {
        PaymentBook book = new PaymentBook();
        Payment payment = payment("p1", "m1", 10_000, List.of("r1"), List.of(1));
        book.add(payment);

        assertSame(payment, book.require("p1"));
        assertTrue(book.coversReservation("r1"));
        assertTrue(book.coversOrder(1));
        assertEquals(List.of(payment), book.forMember("m1"));
    }

    @Test
    void rejectsOverlappingCoverage() {
        PaymentBook book = new PaymentBook();
        book.add(payment("p1", "m1", 10_000, List.of("r1"), List.of(1)));

        assertThrows(IllegalStateException.class,
                () -> book.add(payment("p2", "m2", 5_000, List.of("r1"), List.of(2))));
        assertThrows(IllegalStateException.class,
                () -> book.add(payment("p3", "m2", 5_000, List.of("r2"), List.of(1))));
    }

    @Test
    void refundCannotExceedRemainingAmount() {
        PaymentBook book = new PaymentBook();
        Payment payment = payment("p1", "m1", 10_000, List.of("r1"), List.of(1));
        book.add(payment);
        Refund first = new Refund("f1", "p1", 4_000, PAID_AT.plusSeconds(60), "부분 환불");
        book.addRefund(first);

        assertEquals(4_000, book.refundedWon("p1"));
        assertEquals(6_000, book.remainingWon(payment));
        assertThrows(IllegalStateException.class,
                () -> book.addRefund(new Refund("f2", "p1", 7_000, PAID_AT.plusSeconds(120), "초과")));
        assertThrows(IllegalArgumentException.class,
                () -> book.addRefund(new Refund("f3", "p1", 1_000, PAID_AT.minusSeconds(1), "이전")));
    }

    @Test
    void refundedPaymentCannotBeRemoved() {
        PaymentBook book = new PaymentBook();
        Payment payment = payment("p1", "m1", 10_000, List.of("r1"), List.of(1));
        book.add(payment);
        book.addRefund(new Refund("f1", "p1", 1_000, PAID_AT.plusSeconds(60), "부분 환불"));

        assertThrows(IllegalStateException.class, () -> book.remove(payment));
    }

    @Test
    void copiesLoadedListsAndRejectsMissingPaymentForRefund() {
        Payment payment = payment("p1", "m1", 10_000, List.of("r1"), List.of(1));
        PaymentBook book = new PaymentBook(List.of(payment), List.of());

        assertEquals(List.of(payment), book.payments());
        assertThrows(IllegalArgumentException.class,
                () -> book.addRefund(new Refund("f1", "missing", 1_000, PAID_AT.plusSeconds(60), "없음")));
    }

    private static Payment payment(String id, String memberId, long amount, List<String> reservations,
                                   List<Integer> orders) {
        return new Payment(id, memberId, amount, PaymentMethod.CARD, PAID_AT, "테스트 결제", reservations, orders);
    }
}
