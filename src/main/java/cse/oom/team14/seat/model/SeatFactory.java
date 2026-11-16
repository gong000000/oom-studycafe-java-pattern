package cse.oom.team14.seat.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Factory Method 패턴의 Creator.
 *
 * <p>어떤 좌석(Product)을 만들지는 하위 클래스가 {@link #createSeat}에서 결정한다.
 * 이 클래스의 {@link #createSeats}와 {@link #createDefaultLayout}은 구체 좌석 클래스를 모른 채
 * factory method만 호출한다. 새 좌석 종류는 {@link Seat} 하위 클래스와 이 클래스의 하위 클래스를
 * 추가하면 되고 기존 클래스는 수정하지 않는다.
 */
public abstract class SeatFactory {
    /** Factory Method: 좌석 한 개를 생성한다. */
    public abstract Seat createSeat(int seatNumber, int floor, int zone);

    /** {@code from}~{@code to} 번호의 좌석을 같은 층·구역에 연속 생성한다. */
    public final List<Seat> createSeats(int from, int to, int floor, int zone) {
        if (from > to) throw new IllegalArgumentException("from must not exceed to");
        List<Seat> seats = new ArrayList<>();
        for (int i = from; i <= to; i++) seats.add(createSeat(i, floor, zone));
        return seats;
    }

    /**
     * 최초 실행 시 사용할 기본 배치(1층, A구역 1~6, B구역 7~12).
     * 기본 구현은 이 Creator가 만드는 한 종류의 좌석으로만 채우며,
     * 유형을 섞어 배치하려면 하위 클래스가 재정의한다.
     */
    public List<Seat> createDefaultLayout() {
        List<Seat> seats = new ArrayList<>(createSeats(1, 6, 1, 1));
        seats.addAll(createSeats(7, 12, 1, 2));
        return seats;
    }
}
