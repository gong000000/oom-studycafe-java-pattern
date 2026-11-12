package cse.oom.team14.pricing;

import java.time.Duration;
import java.util.Optional;

public final class TicketSelections {
    private TicketSelections() {
    }

    public static TicketSelection singleUse(int hours) {
        return new TicketSelection.SingleUse(hours);
    }

    public static TicketSelection periodPass(String memberId, int weeks, TimeRange period) {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        if (weeks <= 0) throw new IllegalArgumentException("이용권 기간이 필요합니다.");
        if (period == null) throw new IllegalArgumentException("예약 구간이 필요합니다.");
        TimeRange validity = new TimeRange(period.start(), period.start().plus(Duration.ofDays(7L * weeks)));
        return new TicketSelection.PeriodPass("pass-" + weeks + "w-" + memberId, weeks, validity, Optional.empty());
    }
}
