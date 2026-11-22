package cse.oom.team14.pricing;

import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;

public abstract class TicketTypeStrategy<T extends TicketSelection> implements PricingStrategy {
    private final Class<T> ticketType;

    protected TicketTypeStrategy(Class<T> ticketType) {
        if (ticketType == null) throw new IllegalArgumentException("ticketType must not be null");
        this.ticketType = ticketType;
    }

    @Override
    public final Class<T> ticketType() {
        return ticketType;
    }

    @Override
    public boolean supports(TicketSelection selection) {
        return ticketType.isInstance(selection);
    }

    @Override
    public final PricingQuote calculate(PricingRequest request) {
        if (request == null) throw new IllegalArgumentException("요금 견적 요청이 필요합니다.");
        TicketSelection selection = request.selection();
        if (!ticketType.isInstance(selection)) {
            throw new PricingRejectedException(UNSUPPORTED_TICKET);
        }
        return calculate(request, ticketType.cast(selection));
    }

    protected abstract PricingQuote calculate(PricingRequest request, T ticket);
}
