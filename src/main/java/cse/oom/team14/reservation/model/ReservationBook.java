package cse.oom.team14.reservation.model;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ReservationBook {
    private final Map<String, Reservation> bySeat = new LinkedHashMap<>();

    public ReservationBook() {
    }

    public ReservationBook(Collection<Reservation> initial) {
        putAll(initial);
    }

    public void put(Reservation reservation) {
        if (reservation == null) throw new IllegalArgumentException("reservation must not be null");
        if (bySeat.containsKey(reservation.seatKey())) {
            throw new IllegalStateException("이미 예약 기록이 있는 좌석입니다.");
        }
        bySeat.put(reservation.seatKey(), reservation);
    }

    public void putAll(Collection<Reservation> reservations) {
        if (reservations == null) throw new IllegalArgumentException("reservations must not be null");
        reservations.forEach(this::put);
    }

    public Optional<Reservation> remove(String seatKey) {
        return Optional.ofNullable(bySeat.remove(seatKey));
    }

    public void replace(Reservation expected, Reservation updated) {
        if (!expected.seatKey().equals(updated.seatKey()) || !expected.id().equals(updated.id())) {
            throw new IllegalArgumentException("같은 예약만 변경할 수 있습니다.");
        }
        if (!bySeat.replace(expected.seatKey(), expected, updated)) {
            throw new IllegalStateException("예약이 변경되어 작업을 완료할 수 없습니다.");
        }
    }

    public List<Reservation> clear() {
        List<Reservation> removed = all();
        bySeat.clear();
        return removed;
    }

    public Optional<Reservation> find(String seatKey) {
        return Optional.ofNullable(bySeat.get(seatKey));
    }

    public List<Reservation> all() {
        return List.copyOf(bySeat.values());
    }
}
