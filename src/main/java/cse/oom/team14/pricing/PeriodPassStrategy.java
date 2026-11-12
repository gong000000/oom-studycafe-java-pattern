package cse.oom.team14.pricing;

import static cse.oom.team14.pricing.PricingRejectedException.Reason.ASSIGNED_SEAT_MISMATCH;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.PERIOD_PASS_NOT_VALID;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.UNSUPPORTED_TICKET;

public final class PeriodPassStrategy implements PricingStrategy {
    private final PeriodPassPriceList prices;

    public PeriodPassStrategy(PeriodPassPriceList prices) {
        if (prices == null) throw new IllegalArgumentException("가격표가 필요합니다.");
        this.prices = prices;
    }

    @Override public String id() { return "PERIOD_PASS"; }
    @Override public String displayName() { return "정액권"; }

    @Override
    public boolean supports(PricingRequest request) {
        return request.selection() instanceof TicketSelection.PeriodPass;
    }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        if (!(request.selection() instanceof TicketSelection.PeriodPass pass)) {
            throw new PricingRejectedException(UNSUPPORTED_TICKET);
        }
        if (!pass.validity().contains(request.reservation())) {
            throw new PricingRejectedException(PERIOD_PASS_NOT_VALID);
        }
        if (pass.assignedSeatKey().filter(key -> !key.equals(request.seatKey())).isPresent()) {
            throw new PricingRejectedException(ASSIGNED_SEAT_MISMATCH);
        }
        long price = prices.periodPassPrice(pass.weeks());
        return PricingQuote.of(this, price, request);
    }
}
