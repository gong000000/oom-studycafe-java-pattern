package cse.oom.team14.pricing;

public abstract class PricingDecorator implements PricingStrategy {
    protected final PricingStrategy base;

    protected PricingDecorator(PricingStrategy base) {
        if (base == null) throw new IllegalArgumentException("기본 요금 전략이 필요합니다.");
        this.base = base;
    }

    @Override public String id() { return base.id(); }
    @Override public String displayName() { return base.displayName(); }

    @Override
    public SeatSurchargePolicy seatSurchargePolicy() {
        return base.seatSurchargePolicy();
    }

    @Override
    public boolean supports(TicketSelection selection) {
        return base.supports(selection);
    }
}
