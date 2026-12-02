package com.intelliflood.enums;

public enum NotificationStatus {
    SENT("sent"), SIMULATED("simulated"), FAILED("failed");
    private final String value;
    NotificationStatus(String value) { this.value = value; }
    public String getValue() { return value; }
}
