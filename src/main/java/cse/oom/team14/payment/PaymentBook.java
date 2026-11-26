package cse.oom.team14.payment;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** 결제·환불 목록과 중복 결제·환불 가능 금액을 관리한다. */
public final class PaymentBook implements Serializable {
    private static final long serialVersionUID = 1L;
    private final List<Payment> payments = new ArrayList<>();
    private final List<Refund> refunds = new ArrayList<>();

    public PaymentBook() {
    }

    public PaymentBook(Collection<Payment> payments, Collection<Refund> refunds) {
        if (payments == null || refunds == null) {
            throw new IllegalArgumentException("결제와 환불 목록이 필요합니다.");
        }
        payments.forEach(this::add);
        refunds.forEach(this::addRefund);
    }

    public void add(Payment payment) {
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        if (find(payment.id()).isPresent()) {
            throw new IllegalStateException("이미 등록된 결제입니다: " + payment.id());
        }
        for (Payment existing : payments) {
            if (overlaps(existing, payment)) {
                throw new IllegalStateException("이미 결제된 항목이 포함되어 있습니다.");
            }
        }
        payments.add(payment);
    }

    public void remove(Payment payment) {
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        if (!refundsFor(payment.id()).isEmpty()) {
            throw new IllegalStateException("환불된 결제는 되돌릴 수 없습니다.");
        }
        if (!payments.remove(payment)) {
            throw new IllegalStateException("결제 목록에 없는 결제입니다.");
        }
    }

    public void addRefund(Refund refund) {
        if (refund == null) throw new IllegalArgumentException("환불 정보가 필요합니다.");
        Payment payment = require(refund.paymentId());
        if (refunds.stream().anyMatch(existing -> existing.id().equals(refund.id()))) {
            throw new IllegalStateException("이미 등록된 환불입니다: " + refund.id());
        }
        if (refund.amountWon() > remainingWon(payment)) {
            throw new IllegalStateException("환불 가능 금액을 초과했습니다.");
        }
        if (refund.refundedAt().isBefore(payment.paidAt())) {
            throw new IllegalArgumentException("결제 시각보다 이전에 환불할 수 없습니다.");
        }
        refunds.add(refund);
    }

    public void removeRefund(Refund refund) {
        if (refund == null) throw new IllegalArgumentException("환불 정보가 필요합니다.");
        if (!refunds.remove(refund)) {
            throw new IllegalStateException("환불 목록에 없는 환불입니다.");
        }
    }

    public List<Payment> payments() {
        return List.copyOf(payments);
    }

    public List<Refund> refunds() {
        return List.copyOf(refunds);
    }

    public List<Payment> forMember(String memberId) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        return payments.stream().filter(payment -> payment.memberId().equals(memberId)).toList();
    }

    public Optional<Payment> find(String paymentId) {
        if (paymentId == null || paymentId.isBlank()) return Optional.empty();
        return payments.stream().filter(payment -> payment.id().equals(paymentId)).findFirst();
    }

    public Payment require(String paymentId) {
        return find(paymentId).orElseThrow(() -> new IllegalArgumentException("결제를 찾을 수 없습니다: " + paymentId));
    }

    public List<Refund> refundsFor(String paymentId) {
        if (paymentId == null || paymentId.isBlank()) return List.of();
        return refunds.stream().filter(refund -> refund.paymentId().equals(paymentId)).toList();
    }

    public long refundedWon(String paymentId) {
        long total = 0;
        for (Refund refund : refundsFor(paymentId)) total = Math.addExact(total, refund.amountWon());
        return total;
    }

    public long remainingWon(Payment payment) {
        if (payment == null) throw new IllegalArgumentException("결제 정보가 필요합니다.");
        return payment.amountWon() - refundedWon(payment.id());
    }

    public boolean coversReservation(String reservationId) {
        return payments.stream()
                .filter(this::active)
                .anyMatch(payment -> payment.coversReservation(reservationId));
    }

    public boolean coversOrder(int orderId) {
        return payments.stream()
                .filter(this::active)
                .anyMatch(payment -> payment.coversOrder(orderId));
    }

    private boolean active(Payment payment) {
        return remainingWon(payment) > 0;
    }

    private boolean overlaps(Payment first, Payment second) {
        if (!active(first) || !active(second)) return false;
        if (first.reservationIds().stream().anyMatch(second::coversReservation)) return true;
        return first.orderIds().stream().anyMatch(second::coversOrder);
    }
}
