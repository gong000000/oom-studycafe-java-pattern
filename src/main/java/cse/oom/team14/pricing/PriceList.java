package cse.oom.team14.pricing;

import java.util.List;

public interface PriceList {
    List<Integer> singleUseHours();
    List<Integer> periodPassWeeks();

    long singleUsePrice(int hours);

    long periodPassPrice(int weeks);
}
