package cse.oom.team14.pass;

import cse.oom.team14.pricing.TimeRange;
import java.io.Serializable;
import java.time.Instant;

/** 정액권 상품과 잔여 사용 횟수를 표현한다. */
public record PeriodPass(String id, String memberId, int weeks, Instant purchasedAt,
                         Instant validFrom, Instant validUntil, long priceWon, String paymentId,
                         int totalUses, int remainingUses) implements Serializable {
    private static final long serialVersionUID = 1L;

    public PeriodPass {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("정액권 ID가 필요합니다.");
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        if (weeks <= 0) throw new IllegalArgumentException("정액권 기간은 1주 이상이어야 합니다.");
        if (purchasedAt == null || validFrom == null || validUntil == null) {
            throw new IllegalArgumentException("정액권 구매·유효 기간이 필요합니다.");
        }
        if (!validUntil.isAfter(validFrom)) throw new IllegalArgumentException("정액권 유효 기간이 올바르지 않습니다.");
        if (priceWon < 0) throw new IllegalArgumentException("정액권 가격은 음수일 수 없습니다.");
        if (paymentId == null || paymentId.isBlank()) throw new IllegalArgumentException("결제 ID가 필요합니다.");
        if (totalUses <= 0) throw new IllegalArgumentException("정액권 이용 횟수는 1 이상이어야 합니다.");
        if (remainingUses < 0 || remainingUses > totalUses) {
            throw new IllegalArgumentException("정액권 잔여 횟수가 올바르지 않습니다.");
        }
    }

    public PeriodPass withRemainingUses(int next) {
        return new PeriodPass(id, memberId, weeks, purchasedAt, validFrom, validUntil,
                priceWon, paymentId, totalUses, next);
    }

    public boolean isActive(Instant at) {
        return at != null && !at.isBefore(validFrom) && at.isBefore(validUntil);
    }

    public boolean covers(TimeRange period) {
        return period != null && !period.start().isBefore(validFrom) && !period.end().isAfter(validUntil);
    }

    public String displayName() {
        return weeks + "주 정액권";
    }
}
