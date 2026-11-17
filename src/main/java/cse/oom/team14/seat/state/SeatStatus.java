package cse.oom.team14.seat.state;

import java.util.Optional;

public enum SeatStatus {
    EMPTY("빈좌석", null, false),
    RESERVED("예약", SeatNotice.CHECK_IN_AVAILABLE, false),
    OCCUPIED("사용중", SeatNotice.CHECK_OUT_REMINDER, true),
    AWAY("외출", SeatNotice.CHECK_OUT_REMINDER, false),
    CLEANING("퇴실정리중", null, false);

    private final String label;
    private final SeatNotice notice;
    private final boolean allowsExtension;

    SeatStatus(String label, SeatNotice notice, boolean allowsExtension) {
        this.label = label;
        this.notice = notice;
        this.allowsExtension = allowsExtension;
    }

    public String label() { return label; }
    public Optional<SeatNotice> notice() { return Optional.ofNullable(notice); }
    public boolean allowsExtension() { return allowsExtension; }
}
