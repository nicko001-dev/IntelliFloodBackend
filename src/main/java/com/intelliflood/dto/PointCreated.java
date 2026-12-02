package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PointCreated(
        Long id,
        String code,
        String name,
        String description,
        ZoneOut zone,
        Double latitude,
        Double longitude,
        boolean active,
        boolean simulated,
        @JsonProperty("canal_depth_cm") Double canalDepthCm,
        @JsonProperty("sensor_height_cm") Double sensorHeightCm,
        @JsonProperty("d0_cm") Double d0Cm,
        @JsonProperty("current_level") String currentLevel,
        @JsonProperty("level_color") String levelColor,
        String connectivity,
        @JsonProperty("api_key") String apiKey
) {}
