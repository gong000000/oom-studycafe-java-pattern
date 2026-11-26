package cse.oom.team14.pricing;

/** 이용권별 요금 계산 전략 계약이다. */
public interface PricingStrategy {

    String id();

    String displayName();

    Class<? extends TicketSelection> ticketType();

    PricingQuote calculate(PricingRequest request);

    default SeatSurchargePolicy seatSurchargePolicy() {
        return SeatSurchargePolicy.full();
    }
}
