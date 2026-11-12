package cse.oom.team14.common;

import cse.oom.team14.reservation.model.Reservation;
import java.io.IOException;
import java.util.List;

public interface ReservationStore {
    void saveReservations(List<Reservation> reservations) throws IOException;
    List<Reservation> loadReservations() throws IOException, ClassNotFoundException;
}
