package cse.oom.team14.pricing;

import java.util.List;

/** 정액권 가격표 계약이다. */
public interface PeriodPassPriceList {
    List<Integer> periodPassWeeks();
    long periodPassPrice(int weeks);
}
