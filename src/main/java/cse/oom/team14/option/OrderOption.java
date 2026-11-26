package cse.oom.team14.option;

/** 음료 주문 시 선택하는 부가 옵션과 가격을 정의한다. */
public enum OrderOption {
    MONITOR("모니터", 1_000),
    SILENT_KEYBOARD("무소음 키보드", 500),
    UNLIMITED_DRINK("음료 무제한", 2_000);

    private final String label;
    private final long priceWon;

    OrderOption(String label, long priceWon) {
        this.label = label;
        this.priceWon = priceWon;
    }

    public String label() { return label; }
    public long priceWon() { return priceWon; }
}
