package cse.oom.team14.seat.model;

/** 스터디룸 — 여러 명이 함께 쓰는 독립 공간 (ConcreteProduct). */
public class StudyRoomSeat extends Seat {
    private static final long serialVersionUID = 1L;

    public StudyRoomSeat(int seatNumber, int floor, int zone) {
        super(seatNumber, floor, zone);
    }

    @Override
    public String getTypeName() { return "스터디룸"; }
}
