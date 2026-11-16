package cse.oom.team14.pricing;

public interface PricingStrategy {

    String id();

    String displayName();

    Class<? extends TicketSelection> ticketType();

    PricingQuote calculate(PricingRequest request);
}
