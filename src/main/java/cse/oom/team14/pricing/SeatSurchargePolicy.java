package cse.oom.team14.pricing;

@FunctionalInterface
public interface SeatSurchargePolicy {
    long surcharge(PricingRequest request);

    static SeatSurchargePolicy full() {
        return PricingRequest::seatSurcharge;
    }

    static SeatSurchargePolicy none() {
        return request -> 0;
    }
}
