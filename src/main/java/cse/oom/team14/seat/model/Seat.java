package cse.oom.team14.seat.model;

import cse.oom.team14.core.state.Restorable;
import cse.oom.team14.seat.state.SeatStates;
import cse.oom.team14.seat.state.SeatNotice;
import cse.oom.team14.seat.state.SeatOperation;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.SeatStatus;
import cse.oom.team14.seat.state.SeatTransitionContext;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 좌석 상태·준비 키·예약 시간 규칙을 관리하는 State Context다. */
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
        this.state = SeatStates.empty();
    }

    public void reserve() {
        apply(SeatOperation.RESERVE, null);
    }

    public void cancel() {
        apply(SeatOperation.CANCEL, null);
    }

    public void checkIn() {
        apply(SeatOperation.CHECK_IN, null);
    }

    public void checkOut() {
        apply(SeatOperation.CHECK_OUT, null);
    }

    public void goOut() {
        apply(SeatOperation.GO_OUT, null);
    }

    public void back() {
        apply(SeatOperation.BACK, null);
    }

    public void clean(String readyKey) {
        apply(SeatOperation.CLEAN, readyKey);
    }

    public void reset() {
        apply(SeatOperation.RESET, null);
    }

/** 상태 전이와 준비 키 갱신을 한 경로로 처리한다. */
    private void apply(SeatOperation operation, String readyKey) {
        state = state.next(operation, transitionContext(readyKey));
    }

    private SeatTransitionContext transitionContext(String readyKey) {
        return new SeatTransitionContext() {
            @Override public void clearReadyAfterCleanKey() {
                readiness = SeatReadiness.none();
            }

            @Override public void markReadyAfterCleanKey() {
                readiness = SeatReadiness.ready(readyKey);
            }
        };
    }

/** 역직렬화된 좌석 상태의 유효성을 검증한다. */
    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if (readiness == null) readiness = SeatReadiness.none();
        if (seatNumber <= 0 || floor <= 0 || zone <= 0 || state == null) {
            throw new InvalidObjectException("유효하지 않은 좌석 저장 데이터입니다.");
        }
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
