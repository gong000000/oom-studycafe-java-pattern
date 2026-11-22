package cse.oom.team14.seat.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SeatLayout {
    public record Slot(int floor, int zone, int from, int to, SeatFactory factory) {
        public Slot {
            if (factory == null) throw new IllegalArgumentException("factory must not be null");
            if (floor <= 0 || zone <= 0) throw new IllegalArgumentException("floor/zone must be positive");
            if (from <= 0 || to <= 0) throw new IllegalArgumentException("seat number must be positive");
            if (from > to) throw new IllegalArgumentException("from must not exceed to");
        }
    }

    private final List<Slot> slots;

    public SeatLayout(List<Slot> slots) {
        if (slots == null || slots.isEmpty()) throw new IllegalArgumentException("slots must not be empty");
        this.slots = List.copyOf(slots);
    }

    public static SeatLayout standard() {
        return new SeatLayout(List.of(
                new Slot(1, 1, 1, 4, new OpenSeatFactory()),
                new Slot(1, 1, 5, 6, new FocusRoomSeatFactory()),
                new Slot(1, 2, 7, 8, new StudyRoomSeatFactory()),
                new Slot(1, 2, 9, 12, new OpenSeatFactory()),
                new Slot(2, 1, 1, 8, new OpenSeatFactory()),
                new Slot(2, 2, 1, 4, new StudyRoomSeatFactory()),
                new Slot(2, 3, 1, 4, new LoungeSeatFactory()),
                new Slot(3, 1, 1, 2, new MeetingRoomSeatFactory()),
                new Slot(3, 1, 3, 6, new FocusRoomSeatFactory()),
                new Slot(3, 2, 1, 8, new OpenSeatFactory()),
                new Slot(3, 3, 1, 4, new PhoneBoothSeatFactory())));
    }

    public static SeatLayout exam() {
        return new SeatLayout(List.of(
                new Slot(1, 1, 1, 4, new OpenSeatFactory()),
                new Slot(1, 1, 5, 6, new FocusRoomSeatFactory()),
                new Slot(1, 2, 7, 8, new StudyRoomSeatFactory()),
                new Slot(1, 2, 9, 12, new OpenSeatFactory()),
                new Slot(2, 1, 1, 8, new FocusRoomSeatFactory()),
                new Slot(2, 2, 1, 4, new StudyRoomSeatFactory()),
                new Slot(2, 3, 1, 4, new LoungeSeatFactory()),
                new Slot(3, 1, 1, 2, new MeetingRoomSeatFactory()),
                new Slot(3, 1, 3, 8, new FocusRoomSeatFactory()),
                new Slot(3, 2, 1, 8, new OpenSeatFactory()),
                new Slot(3, 3, 1, 4, new PhoneBoothSeatFactory())));
    }

    public List<Seat> build() {
        List<Seat> seats = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        for (Slot slot : slots) {
            for (Seat seat : slot.factory().createSeats(slot.from(), slot.to(), slot.floor(), slot.zone())) {
                if (!keys.add(seat.getSeatKey())) {
                    throw new IllegalStateException("좌석 배치가 겹칩니다: " + seat.getSeatKey());
                }
                seats.add(seat);
            }
        }
        return seats;
    }
}
