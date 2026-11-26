package cse.oom.team14.pricing;

import java.io.Serializable;

/** 요금 정책 코드·이름·금액을 표현한다. */
public record Charge(String strategyId, String policyName, long feeWon) implements Serializable {
    private static final long serialVersionUID = 1L;

    public Charge {
        if (strategyId == null || strategyId.isBlank()) {
            throw new IllegalArgumentException("요금 정책 코드가 필요합니다.");
        }
        if (policyName == null || policyName.isBlank()) {
            throw new IllegalArgumentException("요금 정책 이름이 필요합니다.");
        }
        if (feeWon < 0) {
            throw new IllegalArgumentException("좌석료는 음수일 수 없습니다.");
        }
    }
}
