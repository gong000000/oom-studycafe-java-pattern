package cse.oom.team14.pricing;

import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;

public abstract class TicketTypeStrategy<T extends TicketSelection> implements PricingStrategy {
    private final Class<T> ticketType;

    protected TicketTypeStrategy(Class<T> ticketType) {
        if (ticketType == null) throw new IllegalArgumentException("ticketType must not be null");
        this.ticketType = ticketType;
    }

    @Override
    public final boolean supports(PricingRequest request) {
        return ticketType.isInstance(request.selection());
    }

    @Override
    public final PricingQuote calculate(PricingRequest request) {
        if (!supports(request)) {
            throw new PricingRejectedException(UNSUPPORTED_TICKET);
        }
        return calculate(request, ticketType.cast(request.selection()));
    }

    protected abstract PricingQuote calculate(PricingRequest request, T ticket);
}
