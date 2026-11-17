package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import java.io.IOException;
import java.util.List;

public interface LegacyDataLoader {
    List<Seat> loadSeats() throws IOException, ClassNotFoundException;

    List<Member> loadMembers() throws IOException, ClassNotFoundException;

    List<Order> loadOrders() throws IOException, ClassNotFoundException;

    List<Reservation> loadReservations() throws IOException, ClassNotFoundException;
}
