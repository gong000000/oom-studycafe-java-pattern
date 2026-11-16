package cse.oom.team14.seat.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 매장 기본 배치를 구성한다. 유형별 Creator에게 구간 단위로 생성을 맡긴다.
 *
 * <pre>
 * A구역(1~6)  : 1~4 오픈석, 5~6 포커스룸
 * B구역(7~12) : 7~8 스터디룸, 9~12 오픈석
 * </pre>
 *
 * 개별 좌석 생성({@link #createSeat})의 기본값은 오픈석이다.
 */
public final class StandardSeatFactory extends SeatFactory {
    private final SeatFactory open = new OpenSeatFactory();
    private final SeatFactory focusRoom = new FocusRoomSeatFactory();
    private final SeatFactory studyRoom = new StudyRoomSeatFactory();

    @Override
    public Seat createSeat(int seatNumber, int floor, int zone) {
        return open.createSeat(seatNumber, floor, zone);
    }

    @Override
    public List<Seat> createDefaultLayout() {
        List<Seat> seats = new ArrayList<>();
        seats.addAll(open.createSeats(1, 4, 1, 1));
        seats.addAll(focusRoom.createSeats(5, 6, 1, 1));
        seats.addAll(studyRoom.createSeats(7, 8, 1, 2));
        seats.addAll(open.createSeats(9, 12, 1, 2));
        return seats;
    }
}
