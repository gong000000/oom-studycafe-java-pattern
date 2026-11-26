package cse.oom.team14.pricing;

/** 지원하지 않는 이용권·할인 조건을 거부한다. */
public final class PricingRejectedException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final Reason reason;

    public PricingRejectedException(Reason reason) {
        super(reason.message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }

    public enum Reason {
        TICKET_DURATION_EXCEEDED("1회 이용권의 시간이 부족합니다. 더 긴 이용권을 선택하세요."),
        PERIOD_PASS_NOT_VALID("기간이용권의 유효기간이 예약 구간 전체를 포함하지 않습니다."),
        UNSUPPORTED_TICKET("선택한 이용권에 해당하는 요금 정책이 없습니다.");

        private final String message;

        Reason(String message) {
            this.message = message;
        }
    }
}
