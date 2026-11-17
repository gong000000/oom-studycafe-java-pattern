package cse.oom.team14.seat.state;

public enum SeatStatus {
    EMPTY("빈좌석"),
    RESERVED("예약"),
    OCCUPIED("사용중"),
    AWAY("외출"),
    CLEANING("퇴실정리중");

    private final String label;

    SeatStatus(String label) {
        this.label = label;
    }

    public String label() { return label; }
}
