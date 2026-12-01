package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record MeasurementOut(
        Long id,
        @JsonProperty("measured_at") Instant measuredAt,
        @JsonProperty("received_at") Instant receivedAt,
        String source,
        boolean simulated,
        @JsonProperty("distance_cm") Double distanceCm,
        @JsonProperty("readings_count") Integer readingsCount,
        @JsonProperty("water_height_cm") Double waterHeightCm,
        @JsonProperty("water_level_pct") Double waterLevelPct,
        @JsonProperty("rise_rate_cm_min") Double riseRateCmMin,
        @JsonProperty("obstruction_pct") Double obstructionPct,
        @JsonProperty("obstruction_class") String obstructionClass,
        @JsonProperty("blockage_detected") boolean blockageDetected,
        @JsonProperty("alert_level") String alertLevel
) {}
