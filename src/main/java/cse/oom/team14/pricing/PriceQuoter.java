package cse.oom.team14.pricing;

/** 요금 견적 계산 계약이다. */
public interface PriceQuoter {
    PricingQuote quote(PricingRequest request);
}
