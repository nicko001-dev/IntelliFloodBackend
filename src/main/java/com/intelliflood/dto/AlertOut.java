package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record AlertOut(
        Long id,
        @JsonProperty("point_id") Long pointId,
        @JsonProperty("point_code") String pointCode,
        @JsonProperty("point_name") String pointName,
        @JsonProperty("zone_id") Long zoneId,
        @JsonProperty("zone_name") String zoneName,
        String commune,
        String level,
        @JsonProperty("level_color") String levelColor,
        String status,
        String reason,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("resolved_at") Instant resolvedAt,
        @JsonProperty("water_height_cm") Double waterHeightCm,
        @JsonProperty("water_level_pct") Double waterLevelPct,
        @JsonProperty("rise_rate_cm_min") Double riseRateCmMin,
        @JsonProperty("obstruction_pct") Double obstructionPct,
        @JsonProperty("obstruction_class") String obstructionClass,
        @JsonProperty("blockage_detected") boolean blockageDetected,
        @JsonProperty("message_residents") String messageResidents,
        @JsonProperty("message_onpc") String messageOnpc,
        @JsonProperty("message_source") String messageSource,
        @JsonProperty("latency_ms") Integer latencyMs
) {}
