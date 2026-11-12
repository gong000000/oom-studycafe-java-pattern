package cse.oom.team14.common;

public interface DataStore extends SeatStore, MemberStore, OrderStore, ReservationStore, CommandLogStore {
    String location();
}
