package cse.oom.team14.seat.model;

import cse.oom.team14.core.state.Restorable;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatNotice;
import cse.oom.team14.seat.state.SeatOperation;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStatus;
import cse.oom.team14.seat.state.SeatTransitionContext;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public abstract class Seat implements Serializable, Restorable<Seat.SeatMemento>, SeatComponent {
    private static final long serialVersionUID = 1L;
    private final int seatNumber;
    private final int floor;
    private final int zone;
    private SeatState state;
    private SeatReadiness readiness = SeatReadiness.none();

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
        state = state.reserve(transitionContext());
    }
    public void cancel()   { state = state.cancel(transitionContext()); }
    public void checkIn()  { state = state.checkIn(transitionContext()); }
    public void checkOut() { state = state.checkOut(transitionContext()); }
    public void goOut()    { state = state.goOut(transitionContext()); }
    public void back()     { state = state.back(transitionContext()); }
    public void clean(String readyKey) {
        state = state.clean(transitionContext(), readyKey);
    }

    public void reset() {
        state = state.reset(transitionContext());
    }

    private SeatTransitionContext transitionContext() {
        return new SeatTransitionContext() {
            @Override
            public void clearReadyAfterCleanKey() {
                clearReadiness();
            }

            @Override
            public void markReadyAfterCleanKey(String readyKey) {
                markReadiness(readyKey);
            }
        };
    }

    private void clearReadiness() {
        readiness = SeatReadiness.none();
    }

    private void markReadiness(String readyKey) {
        readiness = SeatReadiness.ready(readyKey);
    }

    public sealed interface SeatMemento permits BookingSnapshot { }

    private record BookingSnapshot(SeatState state, SeatReadiness readiness) implements SeatMemento {
        private BookingSnapshot {
            if (state == null) throw new IllegalArgumentException("state must not be null");
            if (readiness == null) throw new IllegalArgumentException("readiness must not be null");
        }
    }

    @Override
    public SeatMemento snapshot() {
        return new BookingSnapshot(state, readiness);
    }

    @Override
    public void restore(SeatMemento memento) {
        if (!(memento instanceof BookingSnapshot snapshot)) {
            throw new IllegalArgumentException("유효하지 않은 좌석 스냅샷입니다.");
        }
        this.state = snapshot.state();
        this.readiness = snapshot.readiness();
    }

    public SeatState getState() { return state; }
    public SeatStatus getStatus() { return state.status(); }
    public boolean hasStatus(SeatStatus status) { return getStatus() == status; }
    public boolean can(SeatOperation operation) {
        if (operation == null) throw new IllegalArgumentException("operation must not be null");
        return state.allows(operation);
    }
    public boolean allowsExtension() { return state.allowsExtension(); }
    public Optional<SeatNotice> dueNotice() { return state.dueNotice(); }
    public String getStateName() { return getStatus().label(); }
    public int getSeatNumber() { return seatNumber; }
    public int getFloor() { return floor; }
    public int getZone() { return zone; }
    public char getZoneName() { return zoneName(); }

    @Override public String getName() { return getDisplayName(); }
    @Override public int seatCount() { return 1; }
    @Override public Map<SeatStatus, Integer> statusCounts() { return StatusCounts.of(getStatus()); }
    @Override public List<Seat> seats() { return List.of(this); }

    public abstract String getTypeName();
    public abstract int getCapacity();
    public abstract long getSurchargeWon();

    public int minReservationHours() { return 1; }
    public int maxReservationHours() { return 12; }

    public void validateReservationMinutes(long minutes) {
        long minimum = minReservationHours() * 60L;
        long maximum = maxReservationHours() * 60L;
        if (minutes < minimum || minutes > maximum) {
            throw new IllegalArgumentException(getTypeName() + "은 " + minReservationHours()
                    + "~" + maxReservationHours() + "시간만 예약할 수 있습니다.");
        }
    }

    public boolean isEmpty() { return getStatus() == SeatStatus.EMPTY; }
    public String readyAfterCleanKey() { return readiness.key(); }

    public String getSeatKey() {
        return floor + "F/" + zoneName() + "/" + seatNumber;
    }

    public String getDisplayName() {
        return floor + "F " + zoneName() + "-" + seatNumber;
    }

    private char zoneName() {
        return zoneLetter(zone);
    }

    static char zoneLetter(int zone) {
        return (char) ('A' + zone - 1);
    }

    @Override
    public String toString() {
        return "Seat[type=" + getTypeName() + ", capacity=" + getCapacity()
                + ", floor=" + floor + ", zone=" + zone + ", no=" + seatNumber
                + ", state=" + getStateName() + "]";
    }
}
