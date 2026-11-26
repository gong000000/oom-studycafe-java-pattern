package cse.oom.team14.payment;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** 한 건의 결제 정보를 표현한다. */
public final class Payment implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final String memberId;
    private final long amountWon;
    private final PaymentMethod method;
    private final Instant paidAt;
    private final String description;
    private final List<String> reservationIds;
    private final List<Integer> orderIds;
    private PaymentKind kind;

    public Payment(String id, String memberId, long amountWon, PaymentMethod method,
                   Instant paidAt, String description, List<String> reservationIds,
                   List<Integer> orderIds) {
        this(id, memberId, amountWon, method, paidAt, description, reservationIds, orderIds,
                PaymentKind.SERVICE);
    }

    public Payment(String id, String memberId, long amountWon, PaymentMethod method,
                   Instant paidAt, String description, List<String> reservationIds,
                   List<Integer> orderIds, PaymentKind kind) {
        this.id = id;
        this.memberId = memberId;
        this.amountWon = amountWon;
        this.method = method;
        this.paidAt = paidAt;
        this.description = description;
        this.reservationIds = List.copyOf(reservationIds == null ? List.of() : reservationIds);
        this.orderIds = List.copyOf(orderIds == null ? List.of() : orderIds);
        this.kind = kind == null ? PaymentKind.SERVICE : kind;
        validate();
    }

    public String id() { return id; }
    public String memberId() { return memberId; }
    public long amountWon() { return amountWon; }
    public PaymentMethod method() { return method; }
    public Instant paidAt() { return paidAt; }
    public String description() { return description; }
    public List<String> reservationIds() { return reservationIds; }
    public List<Integer> orderIds() { return orderIds; }
    public PaymentKind kind() { return kind; }

    public boolean coversReservation(String reservationId) {
        return reservationIds.contains(reservationId);
    }

    public boolean coversOrder(int orderId) {
        return orderIds.contains(orderId);
    }

    private void validate() {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("결제 ID가 필요합니다.");
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        if (amountWon <= 0) throw new IllegalArgumentException("결제 금액은 1원 이상이어야 합니다.");
        if (method == null) throw new IllegalArgumentException("결제 수단이 필요합니다.");
        if (paidAt == null) throw new IllegalArgumentException("결제 시각이 필요합니다.");
        if (description == null || description.isBlank()) throw new IllegalArgumentException("결제 설명이 필요합니다.");
        if (reservationIds.stream().anyMatch(value -> value == null || value.isBlank())) {
            throw new IllegalArgumentException("예약 ID는 비어 있을 수 없습니다.");
        }
        if (orderIds.stream().anyMatch(value -> value == null || value <= 0)) {
            throw new IllegalArgumentException("주문 ID는 1 이상이어야 합니다.");
        }
    }

    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (kind == null) kind = PaymentKind.SERVICE;
        validate();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Payment payment)) return false;
        return amountWon == payment.amountWon
                && Objects.equals(id, payment.id)
                && Objects.equals(memberId, payment.memberId)
                && method == payment.method
                && Objects.equals(paidAt, payment.paidAt)
                && Objects.equals(description, payment.description)
                && Objects.equals(reservationIds, payment.reservationIds)
                && Objects.equals(orderIds, payment.orderIds)
                && kind == payment.kind;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, memberId, amountWon, method, paidAt, description, reservationIds, orderIds, kind);
    }

    @Override
    public String toString() {
        return "Payment[id=" + id + ", memberId=" + memberId + ", amountWon=" + amountWon
                + ", method=" + method + ", paidAt=" + paidAt + ", description=" + description
                + ", reservationIds=" + reservationIds + ", orderIds=" + orderIds + ", kind=" + kind + "]";
    }
}
