package cse.oom.team14.seat.model;

import cse.oom.team14.common.state.StateSnapshot;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStatus;
import java.io.Serializable;
import java.util.UUID;

public class Seat implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int seatNumber;
    private final int floor;
    private final int zone;
    private SeatState state;
    private String readyAfterCleanKey;

    public Seat(int seatNumber, int floor, int zone) {
        if (seatNumber <= 0 || floor <= 0 || zone <= 0) {
            throw new IllegalArgumentException("seat/floor/zone must be positive");
        }
        this.seatNumber = seatNumber;
        this.floor = floor;
        this.zone = zone;
        this.state = EmptyState.INSTANCE;
    }

    public void reserve() {
        state = state.reserve();
        readyAfterCleanKey = null;
    }
    public void cancel()   { state = state.cancel(); }
    public void checkIn()  { state = state.checkIn(); }
    public void checkOut() { state = state.checkOut(); }
    public void goOut()    { state = state.goOut(); }
    public void back()     { state = state.back(); }
    public void clean() {
        clean(UUID.randomUUID().toString());
    }

    public void clean(String readyKey) {
        if (readyKey == null || readyKey.isBlank()) {
            throw new IllegalArgumentException("청소 기록 ID가 필요합니다.");
        }
        state = state.clean();
        readyAfterCleanKey = readyKey;
    }

    public void reset() {
        state = state.reset();
        readyAfterCleanKey = null;
    }

    public StateSnapshot<SeatState> snapshot() {
        return new StateSnapshot<>(state, state.status());
    }

    public void restore(StateSnapshot<SeatState> snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot must not be null");
        this.state = snapshot.state();
    }

    public record BookingSnapshot(StateSnapshot<SeatState> state, String readyAfterCleanKey) { }

    public BookingSnapshot bookingSnapshot() {
        return new BookingSnapshot(snapshot(), readyAfterCleanKey);
    }

    public void restoreBookingSnapshot(BookingSnapshot snapshot) {
        restore(snapshot.state());
        readyAfterCleanKey = snapshot.readyAfterCleanKey();
    }

    public SeatState getState() { return state; }
    public String getStateName() { return state.getName(); }
    public int getSeatNumber() { return seatNumber; }
    public int getFloor() { return floor; }
    public int getZone() { return zone; }
    /** 좌석 유형 이름. 기본 좌석은 오픈석이며, 유형이 없던 이전 저장 데이터의 좌석도 오픈석으로 본다. */
    public String getTypeName() { return "오픈석"; }
    public boolean isEmpty() { return state.status() == SeatStatus.EMPTY; }
    public String readyAfterCleanKey() { return readyAfterCleanKey; }

    public String getSeatKey() {
        return floor + "F/" + zoneName() + "/" + seatNumber;
    }

    public String getDisplayName() {
        return floor + "F " + zoneName() + "-" + seatNumber;
    }

    private char zoneName() {
        return (char) ('A' + zone - 1);
    }

    @Override
    public String toString() {
        return "Seat[type=" + getTypeName() + ", floor=" + floor + ", zone=" + zone + ", no=" + seatNumber
                + ", state=" + state.getName() + "]";
    }
}
