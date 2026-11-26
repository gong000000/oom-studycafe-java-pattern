package cse.oom.team14.common;

import cse.oom.team14.member.model.Member;
import cse.oom.team14.order.model.Order;
import cse.oom.team14.reservation.model.Reservation;
import cse.oom.team14.seat.model.Seat;
import java.io.IOException;
import java.util.List;

/** 이전 형식의 좌석·회원·주문·예약 데이터를 읽는 계약이다. */
public interface LegacyDataLoader {
    List<Seat> loadSeats() throws IOException, ClassNotFoundException;

    List<Member> loadMembers() throws IOException, ClassNotFoundException;

    List<Order> loadOrders() throws IOException, ClassNotFoundException;

    List<Reservation> loadReservations() throws IOException, ClassNotFoundException;
}
