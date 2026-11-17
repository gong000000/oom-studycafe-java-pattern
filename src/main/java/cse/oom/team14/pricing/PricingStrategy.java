package cse.oom.team14.pricing;

public interface PricingStrategy {

    String id();

    String displayName();

    boolean supports(TicketSelection selection);

    PricingQuote calculate(PricingRequest request);
}
