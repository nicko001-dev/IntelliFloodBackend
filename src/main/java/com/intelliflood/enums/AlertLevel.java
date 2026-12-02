package com.intelliflood.enums;

public enum AlertLevel {
    VERT("vert", 0, "#2ECC71"),
    ORANGE("orange", 1, "#F39C12"),
    ROUGE("rouge", 2, "#E74C3C");

    private final String value;
    private final int rank;
    private final String color;

    AlertLevel(String value, int rank, String color) {
        this.value = value;
        this.rank = rank;
        this.color = color;
    }

    public String getValue() { return value; }
    public int getRank() { return rank; }
    public String getColor() { return color; }

    public static AlertLevel fromValue(String v) {
        for (AlertLevel l : values()) {
            if (l.value.equalsIgnoreCase(v)) return l;
        }
        return VERT;
    }
}
