package cse.oom.team14.pricing;

@FunctionalInterface

/** 좌석 종류별 추가 요금 계산 계약이다. */
public interface SeatSurchargePolicy {
    long surcharge(PricingRequest request);

    static SeatSurchargePolicy full() {
        return PricingRequest::seatSurcharge;
    }

    static SeatSurchargePolicy none() {
        return request -> 0;
    }
}
