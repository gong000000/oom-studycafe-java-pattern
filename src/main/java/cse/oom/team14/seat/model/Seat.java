package cse.oom.team14.seat.model;

import cse.oom.team14.common.state.StateSnapshot;
import cse.oom.team14.common.state.StatusSnapshot;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatNotice;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStatus;
import java.io.Serial;
import java.io.Serializable;
import java.util.Optional;
import java.util.UUID;

public class Seat implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int seatNumber;
    private final int floor;
    private final int zone;
    private SeatState state;
    private String readyAfterCleanKey;

    Seat(int seatNumber, int floor, int zone) {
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

    public static final class Snapshot implements StateSnapshot<SeatState> {
        private final StatusSnapshot<SeatState, SeatStatus> value;

        private Snapshot(SeatState state) {
            this.value = StatusSnapshot.of(state, SeatState::status);
        }

        @Override
        public SeatState state() {
            return value.state();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Snapshot snapshot && snapshot.value.equals(value);
        }

        @Override
        public int hashCode() {
            return value.hashCode();
        }
    }

    public Snapshot snapshot() {
        return new Snapshot(state);
    }

    public void restore(Snapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot must not be null");
        this.state = snapshot.state();
    }

    public record BookingSnapshot(Snapshot state, String readyAfterCleanKey) {
        public BookingSnapshot {
            if (state == null) throw new IllegalArgumentException("state must not be null");
        }
    }

    public BookingSnapshot bookingSnapshot() {
        return new BookingSnapshot(snapshot(), readyAfterCleanKey);
    }

    public void restoreBookingSnapshot(BookingSnapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("snapshot must not be null");
        restore(snapshot.state());
        readyAfterCleanKey = snapshot.readyAfterCleanKey();
    }

    public SeatState getState() { return state; }
    public SeatStatus getStatus() { return state.status(); }
    public boolean hasStatus(SeatStatus status) { return state.hasStatus(status); }
    public boolean allowsExtension() { return state.allowsExtension(); }
    public Optional<SeatNotice> dueNotice() { return state.dueNotice(); }
    public String getStateName() { return state.getName(); }
    public int getSeatNumber() { return seatNumber; }
    public int getFloor() { return floor; }
    public int getZone() { return zone; }
    public char getZoneName() { return zoneName(); }

    public String getTypeName() { return "오픈석"; }
    public int getCapacity() { return 1; }
    public long getSurchargeWon() { return 0; }
    public boolean isEmpty() { return state.isEmpty(); }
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

    // PR #11까지의 main에서 기본 Seat로 저장한 좌석을 OpenSeat로 복원한다.
    @Serial
    private Object readResolve() {
        Seat openSeat = OpenSeatFactory.INSTANCE.createSeat(seatNumber, floor, zone);
        openSeat.restoreBookingSnapshot(bookingSnapshot());
        return openSeat;
    }

    @Override
    public String toString() {
        return "Seat[type=" + getTypeName() + ", capacity=" + getCapacity()
                + ", floor=" + floor + ", zone=" + zone + ", no=" + seatNumber
                + ", state=" + state.getName() + "]";
    }
}
