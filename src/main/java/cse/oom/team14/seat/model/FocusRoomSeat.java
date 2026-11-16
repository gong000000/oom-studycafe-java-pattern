package cse.oom.team14.seat.model;

/** 포커스룸 — 칸막이로 분리된 1인 집중 좌석 (ConcreteProduct). */
public class FocusRoomSeat extends Seat {
    private static final long serialVersionUID = 1L;

    public FocusRoomSeat(int seatNumber, int floor, int zone) {
        super(seatNumber, floor, zone);
    }

    @Override
    public String getTypeName() { return "포커스룸"; }
}
