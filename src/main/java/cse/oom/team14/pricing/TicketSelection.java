package cse.oom.team14.pricing;

import java.util.Optional;

public sealed interface TicketSelection
        permits TicketSelection.SingleUse, TicketSelection.PeriodPass {

    record SingleUse(int hours) implements TicketSelection {
        public SingleUse {
            if (hours <= 0) {
                throw new IllegalArgumentException("이용 시간은 1시간 이상이어야 합니다.");
            }
        }
    }

    record PeriodPass(String passId, int weeks, TimeRange validity, Optional<String> assignedSeatKey)
            implements TicketSelection {
        public PeriodPass {
            if (passId == null || passId.isBlank()) {
                throw new IllegalArgumentException("이용권 ID가 필요합니다.");
            }
            if (weeks <= 0) {
                throw new IllegalArgumentException("이용권 기간이 필요합니다.");
            }
            if (validity == null || assignedSeatKey == null
                    || assignedSeatKey.filter(String::isBlank).isPresent()) {
                throw new IllegalArgumentException("기간이용권의 유효기간과 좌석 정보를 확인해 주세요.");
            }
        }
    }
}
