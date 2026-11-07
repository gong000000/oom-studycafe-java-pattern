package cse.oom.team14.order.model;

public enum Drink {
    AMERICANO("아메리카노", 3000),
    LATTE("카페라떼", 3500),
    VANILLA_LATTE("바닐라라떼", 4000),
    GREEN_TEA_LATTE("녹차라떼", 4000),
    ICED_TEA("아이스티", 3000);

    private final String label;
    private final int price;

    Drink(String label, int price) {
        this.label = label;
        this.price = price;
    }

    public String getLabel() { return label; }
    public int getPrice() { return price; }

    @Override
    public String toString() {
        return label + " (" + String.format("%,d", price) + "원)";
    }
}
