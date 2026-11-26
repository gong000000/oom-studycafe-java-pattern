package cse.oom.team14.pricing;

import java.util.List;

/** 시간제 이용권 가격표 계약이다. */
public interface SingleUsePriceList {
    List<Integer> singleUseHours();
    long singleUsePrice(int hours);
}
