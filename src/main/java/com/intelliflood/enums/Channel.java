package com.intelliflood.enums;

public enum Channel {
    SMS("sms"), PUSH("push"), EMAIL("email");
    private final String value;
    Channel(String value) { this.value = value; }
    public String getValue() { return value; }
}
