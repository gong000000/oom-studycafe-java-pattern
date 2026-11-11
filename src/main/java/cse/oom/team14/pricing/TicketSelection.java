package cse.oom.team14.pricing;

import java.util.Optional;

/** The ticket explicitly chosen by the member for this reservation. */
public sealed interface TicketSelection
        permits TicketSelection.SingleUse, TicketSelection.PeriodPass, TicketSelection.TimeCredit {

    record SingleUse(int hours) implements TicketSelection {
    }

    /** An empty assignedSeatKey denotes a free-seat pass. */
    record PeriodPass(String passId, TimeRange validity, Optional<String> assignedSeatKey)
            implements TicketSelection {
        public PeriodPass {
            requirePassId(passId);
            if (validity == null || assignedSeatKey == null || assignedSeatKey.filter(String::isBlank).isPresent()) {
                throw new IllegalArgumentException("기간이용권의 유효기간과 좌석 정보를 확인해 주세요.");
            }
        }
    }

    record TimeCredit(String passId, long remainingMinutes) implements TicketSelection {
        public TimeCredit {
            requirePassId(passId);
            if (remainingMinutes < 0) {
                throw new IllegalArgumentException("잔여 시간은 음수일 수 없습니다.");
            }
        }
    }

    private static void requirePassId(String passId) {
        if (passId == null || passId.isBlank()) {
            throw new IllegalArgumentException("이용권 ID가 필요합니다.");
        }
    }
}
