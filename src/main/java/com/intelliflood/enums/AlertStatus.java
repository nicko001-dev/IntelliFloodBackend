package com.intelliflood.enums;

public enum AlertStatus {
    OPEN("open"),
    RESOLVED("resolved");

    private final String value;
    AlertStatus(String value) { this.value = value; }
    public String getValue() { return value; }
}
