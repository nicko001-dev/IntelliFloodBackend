package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record PointOut(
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
        @JsonProperty("water_height_cm") Double waterHeightCm,
        @JsonProperty("water_level_pct") Double waterLevelPct,
        @JsonProperty("rise_rate_cm_min") Double riseRateCmMin,
        @JsonProperty("obstruction_pct") Double obstructionPct,
        @JsonProperty("obstruction_class") String obstructionClass,
        @JsonProperty("blockage_detected") boolean blockageDetected,
        String connectivity,
        @JsonProperty("last_seen_at") Instant lastSeenAt
) {}
