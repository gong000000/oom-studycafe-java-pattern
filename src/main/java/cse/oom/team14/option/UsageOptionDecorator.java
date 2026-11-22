package cse.oom.team14.option;

public abstract class UsageOptionDecorator implements UsagePrice {
    protected final UsagePrice base;
    protected final OrderOption option;

    protected UsageOptionDecorator(UsagePrice base, OrderOption option) {
        if (base == null) throw new IllegalArgumentException("기본 가격이 필요합니다.");
        if (option == null) throw new IllegalArgumentException("옵션이 필요합니다.");
        this.base = base;
        this.option = option;
    }

    @Override
    public long priceWon() {
        return Math.addExact(base.priceWon(), option.priceWon());
    }

    @Override
    public String description() {
        return base.description() + " + " + option.label();
    }
}
