package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import java.io.IOException;
import java.util.List;

public interface DataStore {
    void saveSeats(List<Seat> seats) throws IOException;
    List<Seat> loadSeats() throws IOException, ClassNotFoundException;

    void saveMembers(List<Member> members) throws IOException;
    List<Member> loadMembers() throws IOException, ClassNotFoundException;

    void saveOrders(List<Order> orders) throws IOException;
    List<Order> loadOrders() throws IOException, ClassNotFoundException;

    void saveReservations(List<Reservation> reservations) throws IOException;
    List<Reservation> loadReservations() throws IOException, ClassNotFoundException;

    void appendCommandLog(String line) throws IOException;
    List<String> readCommandLog() throws IOException;
}
