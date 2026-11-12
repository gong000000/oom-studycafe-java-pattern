package cse.oom.team14.pricing;

public interface PriceQuoter {
    PricingQuote quote(PricingRequest request);
}
