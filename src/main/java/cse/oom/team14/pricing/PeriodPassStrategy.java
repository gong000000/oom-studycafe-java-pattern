package cse.oom.team14.pricing;

import static cse.oom.team14.pricing.PricingRejectedException.Reason.PERIOD_PASS_NOT_VALID;

/** 정액권 구매 요금을 계산한다. */
public final class PeriodPassStrategy extends TicketTypeStrategy<TicketSelection.PeriodPass> {
    private final PeriodPassPriceList prices;

    public PeriodPassStrategy(PeriodPassPriceList prices) {
        super(TicketSelection.PeriodPass.class);
        if (prices == null) throw new IllegalArgumentException("가격표가 필요합니다.");
        this.prices = prices;
    }

    @Override public String id() { return PricingIds.PERIOD_PASS; }
    @Override public String displayName() { return "정액권"; }

    @Override public SeatSurchargePolicy seatSurchargePolicy() { return SeatSurchargePolicy.none(); }

    @Override
    protected PricingQuote calculate(PricingRequest request, TicketSelection.PeriodPass pass) {
        if (!pass.validity().contains(request.reservation())) {
            throw new PricingRejectedException(PERIOD_PASS_NOT_VALID);
        }
        long price = prices.periodPassPrice(pass.weeks());
        return PricingQuote.of(id(), displayName(), price, request);
    }
}
