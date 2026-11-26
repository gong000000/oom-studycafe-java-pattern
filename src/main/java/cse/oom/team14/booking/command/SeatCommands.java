package cse.oom.team14.booking.command;

import cse.oom.team14.core.command.Command;
import cse.oom.team14.core.command.MacroCommand;
import cse.oom.team14.seat.model.Seat;
import java.util.List;

/** 좌석 상태 전이 명령을 생성하는 팩토리 역할을 한다. */
public final class SeatCommands {
    private SeatCommands() { }

    public static Command reserve(Seat seat)  { return new SeatTransitionCommand(seat, "예약", Seat::reserve); }
    public static Command cancel(Seat seat)   { return new SeatTransitionCommand(seat, "예약취소", Seat::cancel); }
    public static Command checkIn(Seat seat)  { return new SeatTransitionCommand(seat, "입실", Seat::checkIn); }
    public static Command checkOut(Seat seat) { return new SeatTransitionCommand(seat, "퇴실", Seat::checkOut); }
    public static Command goOut(Seat seat)    { return new SeatTransitionCommand(seat, "외출", Seat::goOut); }
    public static Command back(Seat seat)     { return new SeatTransitionCommand(seat, "복귀", Seat::back); }
    public static Command clean(Seat seat)    { return new CleanCommand(seat); }
    public static Command reset(Seat seat)    { return new SeatTransitionCommand(seat, "초기화", Seat::reset); }

    public static Command resetAll(List<Seat> seats) {
        if (seats == null) throw new IllegalArgumentException("seats must not be null");
        return new MacroCommand("좌석 전체 초기화", seats.stream().<Command>map(SeatCommands::reset).toList());
    }
}
