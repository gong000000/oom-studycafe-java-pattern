package cse.oom.team14.booking;

import cse.oom.team14.booking.command.CancelCommand;
import cse.oom.team14.booking.command.CommandManager;
import cse.oom.team14.booking.command.ReserveCommand;
import cse.oom.team14.pricing.PricingQuote;
import cse.oom.team14.pricing.PricingRequest;
import cse.oom.team14.pricing.PricingService;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import cse.oom.team14.seat.model.Seat;
import cse.oom.team14.seat.state.ReservedState;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class BookingService {
    private final PricingService pricing;
    private final CommandManager commandManager;
    private final Map<String, Reservation> reservations = new LinkedHashMap<>();

    public BookingService(PricingService pricing, CommandManager commandManager) {
        if (pricing == null) throw new IllegalArgumentException("요금 서비스가 필요합니다.");
        if (commandManager == null) throw new IllegalArgumentException("명령 관리자가 필요합니다.");
        this.pricing = pricing;
        this.commandManager = commandManager;
    }

    public PricingQuote quote(Seat seat, TimeRange period, TicketSelection selection) {
        return pricing.quote(new PricingRequest(period, seat.getSeatKey(), selection));
    }

    public Reservation reserve(String memberId, Seat seat, TimeRange period, TicketSelection selection) {
        PricingQuote quote = quote(seat, period, selection);
        commandManager.execute(new ReserveCommand(seat));
        Reservation reservation = new Reservation(memberId, seat.getSeatKey(), period,
                quote.seatFeeWon(), quote.strategyId());
        reservations.put(seat.getSeatKey(), reservation);
        return reservation;
    }

    public void cancel(Seat seat) {
        commandManager.execute(new CancelCommand(seat));
        reservations.remove(seat.getSeatKey());
    }

    public Optional<Reservation> find(Seat seat) {
        if (!(seat.getState() instanceof ReservedState)) {
            return Optional.empty();
        }
        return Optional.ofNullable(reservations.get(seat.getSeatKey()));
    }

    public List<Reservation> reservations() {
        return List.copyOf(reservations.values());
    }
}
