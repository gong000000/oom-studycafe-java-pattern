package cse.oom.team14.payment;

import java.io.Serializable;
import java.time.Instant;

/** 한 건의 환불 정보를 표현한다. */
public record Refund(String id, String paymentId, long amountWon, Instant refundedAt, String reason)
        implements Serializable {
    private static final long serialVersionUID = 1L;

    public Refund {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("환불 ID가 필요합니다.");
        if (paymentId == null || paymentId.isBlank()) throw new IllegalArgumentException("결제 ID가 필요합니다.");
        if (amountWon <= 0) throw new IllegalArgumentException("환불 금액은 1원 이상이어야 합니다.");
        if (refundedAt == null) throw new IllegalArgumentException("환불 시각이 필요합니다.");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("환불 사유가 필요합니다.");
    }
}
