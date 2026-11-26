package cse.oom.team14.seat.model;

/** 좌석 종류별 Factory를 제공한다. */
public final class SeatFactories {
    private SeatFactories() { }

    public static SeatFactory open() {
        return OpenSeat::new;
    }

    public static SeatFactory focusRoom() {
        return FocusRoomSeat::new;
    }

    public static SeatFactory studyRoom() {
        return StudyRoomSeat::new;
    }

    public static SeatFactory meetingRoom() {
        return MeetingRoomSeat::new;
    }

    public static SeatFactory lounge() {
        return LoungeSeat::new;
    }

    public static SeatFactory phoneBooth() {
        return PhoneBoothSeat::new;
    }
}
