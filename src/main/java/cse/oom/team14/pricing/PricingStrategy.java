package cse.oom.team14.pricing;

public interface PricingStrategy {

    String id();

    String displayName();

    boolean supports(TicketSelection selection);

    PricingQuote calculate(PricingRequest request);

    default SeatSurchargePolicy seatSurchargePolicy() {
        return SeatSurchargePolicy.full();
    }

    default PricingQuote calculateWithSurcharge(PricingRequest request) {
        return calculate(request).plusSurcharge(seatSurchargePolicy().surcharge(request));
    }
}
