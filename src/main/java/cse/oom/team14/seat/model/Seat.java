package cse.oom.team14.seat.model;

import cse.oom.team14.core.state.StateSnapshot;
import cse.oom.team14.core.state.StatusSnapshot;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatNotice;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStatus;
import java.io.Serializable;
import java.util.Optional;
import java.util.UUID;

public abstract class Seat implements Serializable {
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
        state = EmptyState.INSTANCE;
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
    public boolean hasStatus(SeatStatus status) { return getStatus() == status; }
    public boolean allowsExtension() { return getStatus().allowsExtension(); }
    public Optional<SeatNotice> dueNotice() { return getStatus().notice(); }
    public String getStateName() { return getStatus().label(); }
    public int getSeatNumber() { return seatNumber; }
    public int getFloor() { return floor; }
    public int getZone() { return zone; }
    public char getZoneName() { return zoneName(); }

    public abstract String getTypeName();
    public abstract int getCapacity();
    public abstract long getSurchargeWon();
    public boolean isEmpty() { return getStatus() == SeatStatus.EMPTY; }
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
        return "Seat[type=" + getTypeName() + ", capacity=" + getCapacity()
                + ", floor=" + floor + ", zone=" + zone + ", no=" + seatNumber
                + ", state=" + getStateName() + "]";
    }
}
