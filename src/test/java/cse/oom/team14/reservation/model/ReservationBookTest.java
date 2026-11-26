package cse.oom.team14.reservation.model;

import cse.oom.team14.pricing.TimeRange;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReservationBookTest {
    private static Reservation reservation(String seatKey) {
        Instant start = Instant.parse("2026-11-10T01:00:00Z");
        return new Reservation("m1", seatKey, new TimeRange(start, start.plusSeconds(7200)), new cse.oom.team14.pricing.Charge("HOURLY", "시간제", 3_000));
    }

    @Test
    void storesOneRecordPerSeat() {
        ReservationBook book = new ReservationBook();
        book.put(reservation("1F/A/1"));

        assertThrows(IllegalStateException.class, () -> book.put(reservation("1F/A/1")));
        assertEquals(1, book.all().size());
    }

    @Test
    void rejectsTheSameReservationIdOnAnotherSeat() {
        ReservationBook book = new ReservationBook();
        Reservation first = reservation("1F/A/1");
        book.put(first);
        Reservation duplicate = new Reservation(first.memberId(), "1F/A/2", first.period(),
                first.charge(), first.id());

        assertThrows(IllegalStateException.class, () -> book.put(duplicate));
        assertEquals(1, book.all().size());
    }

    @Test
    void clearReturnsWhatItRemovedSoItCanBePutBack() {
        ReservationBook book = new ReservationBook(List.of(reservation("1F/A/1"), reservation("1F/A/2")));

        List<Reservation> removed = book.clear();

        assertTrue(book.all().isEmpty());
        book.putAll(removed);
        assertEquals(2, book.all().size());
    }

    @Test
    void recordsSurviveJavaSerialization() throws Exception {
        Reservation original = reservation("1F/A/3");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(original);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            assertEquals(original, in.readObject());
        }
    }
}
