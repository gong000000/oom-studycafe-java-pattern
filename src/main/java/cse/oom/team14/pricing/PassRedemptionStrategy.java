package cse.oom.team14.pricing;

public final class PassRedemptionStrategy extends TicketTypeStrategy<TicketSelection.PassRedemption> {
    public static final String ID = "PERIOD_PASS";
    public static final String DISPLAY_NAME = "정액권 사용";

    public PassRedemptionStrategy() {
        super(TicketSelection.PassRedemption.class);
    }

    @Override public String id() { return ID; }
    @Override public String displayName() { return DISPLAY_NAME; }

    @Override public SeatSurchargePolicy seatSurchargePolicy() { return SeatSurchargePolicy.none(); }

    @Override
    protected PricingQuote calculate(PricingRequest request, TicketSelection.PassRedemption ticket) {
        return PricingQuote.of(id(), displayName(), 0, request);
    }
}
