package cse.oom.team14.pricing;

import static cse.oom.team14.pricing.PricingRejectedException.Reason.ASSIGNED_SEAT_MISMATCH;
import static cse.oom.team14.pricing.PricingRejectedException.Reason.PERIOD_PASS_NOT_VALID;

public final class PeriodPassStrategy implements PricingStrategy {
    @Override public String id() { return "정액권"; }

    @Override
    public boolean supports(PricingRequest request) {
        return request.selection() instanceof TicketSelection.PeriodPass;
    }

    @Override
    public PricingQuote calculate(PricingRequest request) {
        if (!(request.selection() instanceof TicketSelection.PeriodPass pass)) {
            throw new IllegalStateException("정액권 요금에는 기간이용권이 필요합니다.");
        }
        if (!pass.validity().contains(request.reservation())) {
            throw new PricingRejectedException(PERIOD_PASS_NOT_VALID);
        }
        if (pass.assignedSeatKey().filter(key -> !key.equals(request.seatKey())).isPresent()) {
            throw new PricingRejectedException(ASSIGNED_SEAT_MISMATCH);
        }
        PricingCatalog.PeriodOffer offer = PricingCatalog.periodOffer(pass.weeks());
        return new PricingQuote(id(), offer.priceWon(), request);
    }
}
