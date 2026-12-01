package com.intelliflood.enums;

public enum ObstructionClass {
    LIBRE("libre", 0),
    PARTIELLE("partielle", 1),
    FORTE("forte", 2),
    CRITIQUE("critique", 3);

    private final String value;
    private final int rank;

    ObstructionClass(String value, int rank) {
        this.value = value;
        this.rank = rank;
    }

    public String getValue() { return value; }
    public int getRank() { return rank; }

    public static ObstructionClass fromValue(String v) {
        if (v == null) return null;
        for (ObstructionClass c : values()) {
            if (c.value.equalsIgnoreCase(v)) return c;
        }
        return null;
    }
}
