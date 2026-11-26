package cse.oom.team14.reservation.model;

/** 예약·취소·연장·퇴실 이력 종류를 정의한다. */
public enum ReservationAction {
    RESERVED("예약"),
    CANCELED("예약 취소"),
    CHECKED_OUT("퇴실"),
    EXTENDED("연장");

    private final String label;

    ReservationAction(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
