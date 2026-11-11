package cse.oom.team14.pricing;

public interface PricingStrategy {
    String id();
    boolean supports(PricingRequest request);
    PricingQuote calculate(PricingRequest request);
}
