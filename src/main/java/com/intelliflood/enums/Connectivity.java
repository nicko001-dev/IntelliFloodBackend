package com.intelliflood.enums;

public enum Connectivity {
    ONLINE("en_ligne"),
    OFFLINE("hors_ligne"),
    UNKNOWN("inconnu");

    private final String value;
    Connectivity(String value) { this.value = value; }
    public String getValue() { return value; }
}
