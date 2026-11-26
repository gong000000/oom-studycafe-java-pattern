package cse.oom.team14.order.model;

/** 음료 메뉴·가격·카테고리를 정의한다. */
public enum Drink {
    AMERICANO("아메리카노", 3000, DrinkCategory.COFFEE),
    LATTE("카페라떼", 3500, DrinkCategory.COFFEE),
    VANILLA_LATTE("바닐라라떼", 4000, DrinkCategory.COFFEE),
    GREEN_TEA_LATTE("녹차라떼", 4000, DrinkCategory.TEA),
    ICED_TEA("아이스티", 3000, DrinkCategory.TEA),
    CHAMOMILE("캐모마일", 3500, DrinkCategory.TEA),
    GRAPEFRUIT_ADE("자몽에이드", 4500, DrinkCategory.ADE),
    LEMON_ADE("레몬에이드", 4500, DrinkCategory.ADE),
    ORANGE_JUICE("오렌지주스", 3000, DrinkCategory.BOTTLE),
    WATER("생수", 1000, DrinkCategory.BOTTLE);

    private final String label;
    private final int price;
    private final DrinkCategory category;

    Drink(String label, int price, DrinkCategory category) {
        this.label = label;
        this.price = price;
        this.category = category;
    }

    public String getLabel() { return label; }
    public int getPrice() { return price; }
    public DrinkCategory getCategory() { return category; }
    public String getMenuLabel() { return category.label() + " · " + label; }

    @Override
    public String toString() {
        return label + " (" + String.format("%,d", price) + "원)";
    }
}
