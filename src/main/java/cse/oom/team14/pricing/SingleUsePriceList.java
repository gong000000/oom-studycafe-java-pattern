package cse.oom.team14.pricing;

import java.util.List;

public interface SingleUsePriceList {
    List<Integer> singleUseHours();
    long singleUsePrice(int hours);
}
