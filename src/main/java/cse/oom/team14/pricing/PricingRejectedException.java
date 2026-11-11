package cse.oom.team14.pricing;

public final class PricingRejectedException extends IllegalStateException {
    private static final long serialVersionUID = 1L;
    private final Reason reason;

    PricingRejectedException(Reason reason) {
        super(reason.message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }

    public enum Reason {
        TICKET_DURATION_EXCEEDED("1회 이용권의 시간이 부족합니다. 연장 또는 추가 구매가 필요합니다."),
        OUTSIDE_RESERVED_TIME("예약 범위를 벗어났습니다. 연장 또는 추가 구매가 필요합니다."),
        PERIOD_PASS_NOT_VALID("기간이용권의 유효기간이 예약 구간 전체를 포함하지 않습니다."),
        ASSIGNED_SEAT_MISMATCH("기간이용권의 지정 좌석과 예약 좌석이 다릅니다."),
        INSUFFICIENT_TIME_CREDIT("시간충전권의 잔여 시간이 부족합니다.");

        private final String message;

        Reason(String message) {
            this.message = message;
        }
    }
}
