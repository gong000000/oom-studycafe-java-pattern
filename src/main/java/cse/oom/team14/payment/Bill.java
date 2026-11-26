package cse.oom.team14.payment;

import java.util.List;

/** 회원의 미결제 청구 항목 목록이다. */
public record Bill(String memberId, List<BillLine> lines) {
    public Bill {
        if (memberId == null || memberId.isBlank()) throw new IllegalArgumentException("회원 ID가 필요합니다.");
        lines = List.copyOf(lines == null ? List.of() : lines);
    }

    public long totalWon() {
        long total = 0;
        for (BillLine line : lines) total = Math.addExact(total, line.amountWon());
        return total;
    }

    public long seatFeeWon() {
        return sum(BillItemType.SEAT);
    }

    public long drinkFeeWon() {
        return sum(BillItemType.DRINK);
    }

    public List<String> reservationIds() {
        return lines.stream()
                .filter(line -> line.type() == BillItemType.SEAT)
                .map(BillLine::referenceId)
                .toList();
    }

    public List<Integer> orderIds() {
        return lines.stream()
                .filter(line -> line.type() == BillItemType.DRINK)
                .map(line -> Integer.parseInt(line.referenceId()))
                .toList();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public String summary() {
        if (lines.isEmpty()) return "결제할 항목 없음";
        if (lines.size() == 1) return lines.get(0).description();
        return lines.get(0).description() + " 외 " + (lines.size() - 1) + "건";
    }

    private long sum(BillItemType type) {
        long total = 0;
        for (BillLine line : lines) {
            if (line.type() == type) total = Math.addExact(total, line.amountWon());
        }
        return total;
    }
}
