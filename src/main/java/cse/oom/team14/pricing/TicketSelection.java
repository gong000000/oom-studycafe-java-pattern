package cse.oom.team14.pricing;

public sealed interface TicketSelection permits TicketSelection.SingleUse, TicketSelection.PeriodPass,
        TicketSelection.PassRedemption {

    record SingleUse(int hours) implements TicketSelection {
        public SingleUse {
            if (hours <= 0) {
                throw new IllegalArgumentException("이용 시간은 1시간 이상이어야 합니다.");
            }
        }
    }

    record PeriodPass(String passId, int weeks, TimeRange validity) implements TicketSelection {
        public PeriodPass {
            if (passId == null || passId.isBlank()) {
                throw new IllegalArgumentException("이용권 ID가 필요합니다.");
            }
            if (weeks <= 0) {
                throw new IllegalArgumentException("이용권 기간이 필요합니다.");
            }
            if (validity == null) {
                throw new IllegalArgumentException("기간이용권의 유효기간을 입력해 주세요.");
            }
        }
    }

    record PassRedemption(String passId, int weeks) implements TicketSelection {
        public PassRedemption {
            if (passId == null || passId.isBlank()) {
                throw new IllegalArgumentException("이용권 ID가 필요합니다.");
            }
            if (weeks <= 0) {
                throw new IllegalArgumentException("이용권 기간이 필요합니다.");
            }
        }
    }
}
