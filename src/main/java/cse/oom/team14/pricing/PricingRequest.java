package cse.oom.team14.pricing;

public record PricingRequest(TimeRange reservation, String seatKey, TicketSelection selection) {
    public PricingRequest {
        if (reservation == null || seatKey == null || seatKey.isBlank() || selection == null) {
            throw new IllegalArgumentException("예약 구간, 좌석 키, 선택한 이용권이 필요합니다.");
        }
    }
}
