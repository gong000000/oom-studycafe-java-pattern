package cse.oom.team14.seat.model;

import cse.oom.team14.common.state.StateSnapshot;
import cse.oom.team14.seat.state.EmptyState;
import cse.oom.team14.seat.state.SeatState;
import cse.oom.team14.seat.state.OccupiedState;
import cse.oom.team14.seat.state.ReservedState;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SeatTest {
    @Test
    void displayName() {
        assertEquals("1F A-3", new Seat(3, 1, 1).getDisplayName());
        assertEquals("2F B-9", new Seat(9, 2, 2).getDisplayName());
    }

    @Test
    @SuppressWarnings("unchecked")
    void seatStateSurvivesSerialization() throws Exception {
        Seat seat = new Seat(5, 1, 2);
        seat.reserve();
        seat.checkIn();
        List<Seat> list = new ArrayList<>(List.of(seat));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(list);
        }
        List<Seat> restored;
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            restored = (List<Seat>) ois.readObject();
        }

        Seat r = restored.get(0);
        assertEquals(5, r.getSeatNumber());
        assertEquals(2, r.getZone());
        assertTrue(r.getState() instanceof OccupiedState);
        assertSame(OccupiedState.INSTANCE, r.getState());
        r.checkOut();
        assertEquals("퇴실정리중", r.getStateName());
    }

    @Test
    void displayNameSupportsMoreThanTwoZones() {
        assertEquals("1F C-4", new Seat(4, 1, 3).getDisplayName());
    }

    @Test
    void resetReturnsAnyStateToEmpty() {
        Seat seat = new Seat(1, 1, 1);
        seat.reserve();
        seat.checkIn();
        seat.reset();
        assertSame(EmptyState.INSTANCE, seat.getState());
        seat.reserve();
    }

    @Test
    void snapshotRestoresTheStateThatWasCaptured() {
        Seat seat = new Seat(1, 1, 1);
        StateSnapshot<SeatState> empty = seat.snapshot();
        seat.reserve();
        seat.checkIn();

        seat.restore(empty);

        assertSame(EmptyState.INSTANCE, seat.getState());
    }

    @Test
    void restoreRejectsNull() {
        Seat seat = new Seat(1, 1, 1);
        assertThrows(IllegalArgumentException.class, () -> seat.restore(null));
    }

    @Test
    void snapshotsOfDifferentStatesAreNotEqual() {
        Seat seat = new Seat(1, 1, 1);
        StateSnapshot<SeatState> empty = seat.snapshot();
        seat.reserve();

        assertNotEquals(empty, seat.snapshot());
    }
}
