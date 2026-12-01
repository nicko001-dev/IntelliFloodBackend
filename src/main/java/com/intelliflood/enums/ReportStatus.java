package com.intelliflood.enums;

public enum ReportStatus {
    NEW("new"), VERIFIED("verified"), REJECTED("rejected");
    private final String value;
    ReportStatus(String value) { this.value = value; }
    public String getValue() { return value; }
}
