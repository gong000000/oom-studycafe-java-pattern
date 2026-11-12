package cse.oom.team14.pricing;

import java.util.List;

public interface PeriodPassPriceList {
    List<Integer> periodPassWeeks();
    long periodPassPrice(int weeks);
}
