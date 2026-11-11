package cse.oom.team14.pricing;

interface PricingStrategy {
    PricingQuote calculate(PricingRequest request);
}
