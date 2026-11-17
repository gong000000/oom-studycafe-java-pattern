package cse.oom.team14.pricing;

public interface DiscountPolicy {
    boolean appliesTo(TimeRange reservation);

    int percent();

    String label();
}
