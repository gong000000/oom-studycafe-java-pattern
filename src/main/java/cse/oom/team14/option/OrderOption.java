package cse.oom.team14.option;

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

    public UsagePrice decorate(UsagePrice base) {
        return switch (this) {
            case MONITOR -> new MonitorOption(base);
            case SILENT_KEYBOARD -> new SilentKeyboardOption(base);
            case UNLIMITED_DRINK -> new UnlimitedDrinkOption(base);
        };
    }
}
