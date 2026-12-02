package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AiPreviewIn(
        @NotBlank @JsonProperty("zone_name") String zoneName,
        @NotBlank String commune,
        @NotBlank @JsonProperty("point_name") String pointName,
        @NotBlank @Pattern(regexp = "^(orange|rouge)$") String level,
        @JsonProperty("water_level_pct") Double waterLevelPct,
        @JsonProperty("water_height_cm") Double waterHeightCm,
        @JsonProperty("rise_rate_cm_min") Double riseRateCmMin,
        @JsonProperty("obstruction_pct") Double obstructionPct,
        @JsonProperty("obstruction_class") String obstructionClass,
        @JsonProperty("blockage_detected") boolean blockageDetected
) {}
