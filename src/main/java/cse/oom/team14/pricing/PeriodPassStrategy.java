package cse.oom.team14.pricing;

import static cse.oom.team14.pricing.PricingRejectedException.Reason.ASSIGNED_SEAT_MISMATCH;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.PERIOD_PASS_NOT_VALID;

public final class PeriodPassStrategy extends TicketTypeStrategy<TicketSelection.PeriodPass> {
    private final PeriodPassPriceList prices;

    public PeriodPassStrategy(PeriodPassPriceList prices) {
        super(TicketSelection.PeriodPass.class);
        if (prices == null) throw new IllegalArgumentException("가격표가 필요합니다.");
        this.prices = prices;
    }

    @Override public String id() { return "PERIOD_PASS"; }
    @Override public String displayName() { return "정액권"; }

    @Override
    protected PricingQuote calculate(PricingRequest request, TicketSelection.PeriodPass pass) {
        if (!pass.validity().contains(request.reservation())) {
            throw new PricingRejectedException(PERIOD_PASS_NOT_VALID);
        }
        if (pass.assignedSeatKey().filter(key -> !key.equals(request.seatKey())).isPresent()) {
            throw new PricingRejectedException(ASSIGNED_SEAT_MISMATCH);
        }
        long price = prices.periodPassPrice(pass.weeks());
        return PricingQuote.of(id(), displayName(), price, request);
    }
}
