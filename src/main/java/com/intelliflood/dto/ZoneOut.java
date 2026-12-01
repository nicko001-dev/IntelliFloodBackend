package com.intelliflood.dto;

public record ZoneOut(
        Long id,
        String slug,
        String name,
        String commune,
        Double latitude,
        Double longitude
) {}
