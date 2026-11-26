package cse.oom.team14.order.model;

/** 음료 카테고리와 표시명을 정의한다. */
public enum DrinkCategory {
    COFFEE("커피"),
    TEA("차"),
    ADE("에이드"),
    BOTTLE("병음료");

    private final String label;

    DrinkCategory(String label) { this.label = label; }

    public String label() { return label; }
}
