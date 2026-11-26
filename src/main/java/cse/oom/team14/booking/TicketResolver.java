package cse.oom.team14.booking;

import cse.oom.team14.pass.PeriodPass;
import cse.oom.team14.pass.PeriodPassBook;
import cse.oom.team14.pricing.TicketSelection;
import cse.oom.team14.pricing.TimeRange;
import java.time.Clock;
import java.util.Optional;

/** 회원의 정액권 보유 여부에 따라 이용권을 PassRedemption으로 치환한다. */
final class TicketResolver {
    record Resolved(TicketSelection forPricing, Optional<PeriodPass> redeemedPass) { }

    private final PeriodPassBook passes;
    private final Clock clock;

    TicketResolver(PeriodPassBook passes, Clock clock) {
        if (passes == null) throw new IllegalArgumentException("정액권 저장소가 필요합니다.");
        if (clock == null) throw new IllegalArgumentException("시계가 필요합니다.");
        this.passes = passes;
        this.clock = clock;
    }

    Resolved resolveForQuote(String memberId, TicketSelection selection, TimeRange period) {
        requireNotDirectRedemption(selection);
        if (!(selection instanceof TicketSelection.PeriodPass requested) || memberId == null) {
            return new Resolved(selection, Optional.empty());
        }
        Optional<PeriodPass> pass = passes.findActive(memberId, requested.weeks(), clock.instant(), period);
        return pass.map(value -> new Resolved(new TicketSelection.PassRedemption(), Optional.of(value)))
                .orElseGet(() -> new Resolved(selection, Optional.empty()));
    }

/** 사용 가능한 정액권이 있을 때만 PassRedemption으로 치환한다. */
    Resolved resolveForReserve(String memberId, TicketSelection selection, TimeRange period) {
        requireNotDirectRedemption(selection);
        if (!(selection instanceof TicketSelection.PeriodPass requested)) {
            return new Resolved(selection, Optional.empty());
        }
        PeriodPass pass = passes.requireActive(memberId, requested.weeks(), clock.instant(), period);
        return new Resolved(new TicketSelection.PassRedemption(), Optional.of(pass));
    }

    private static void requireNotDirectRedemption(TicketSelection selection) {
        if (selection instanceof TicketSelection.PassRedemption) {
            throw new IllegalArgumentException("정액권 사용은 보유한 정액권을 선택해야 합니다.");
        }
    }
}
