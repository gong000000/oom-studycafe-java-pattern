package cse.oom.team14.payment;

/** 청구서의 한 항목을 표현한다. */
public record BillLine(BillItemType type, String referenceId, String description, long amountWon) {
    public BillLine {
        if (type == null) throw new IllegalArgumentException("청구 항목 종류가 필요합니다.");
        if (referenceId == null || referenceId.isBlank()) {
            throw new IllegalArgumentException("청구 항목 참조 ID가 필요합니다.");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("청구 항목 설명이 필요합니다.");
        }
        if (amountWon < 0) throw new IllegalArgumentException("청구 금액은 음수일 수 없습니다.");
    }
}
