package cse.oom.team14.pricing;

/** 요금 계산에 필요한 예약 구간·좌석·이용권을 담는다. */
public record PricingRequest(TimeRange reservation, String seatKey, TicketSelection selection, long seatSurcharge) {
    public PricingRequest(TimeRange reservation, String seatKey, TicketSelection selection) {
        this(reservation, seatKey, selection, 0);
    }

    public PricingRequest {
        if (reservation == null || seatKey == null || seatKey.isBlank() || selection == null) {
            throw new IllegalArgumentException("예약 구간, 좌석 키, 이용권이 필요합니다.");
        }
        if (seatSurcharge < 0) throw new IllegalArgumentException("좌석 추가 요금은 음수일 수 없습니다.");
    }
}
