package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

public record PointCreate(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,40}$") String code,
        @NotBlank @Size(min = 2, max = 120) String name,
        @Size(max = 1000) String description,
        @NotNull @JsonProperty("zone_id") Long zoneId,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        Boolean active,
        Boolean simulated,
        @NotNull @DecimalMin("0.1") @DecimalMax("1000.0") @JsonProperty("canal_depth_cm") Double canalDepthCm,
        @NotNull @DecimalMin("0.1") @DecimalMax("400.0") @JsonProperty("sensor_height_cm") Double sensorHeightCm,
        @DecimalMin("2.0") @DecimalMax("400.0") @JsonProperty("d0_cm") Double d0Cm,
        @DecimalMin("0.1") @DecimalMax("100.0") @JsonProperty("orange_pct") Double orangePct,
        @DecimalMin("0.1") @DecimalMax("200.0") @JsonProperty("red_pct") Double redPct,
        @DecimalMin("0.1") @JsonProperty("fast_rise_cm_min") Double fastRiseCmMin,
        @DecimalMin("0.0") @DecimalMax("100.0") @JsonProperty("fast_rise_min_pct") Double fastRiseMinPct,
        @DecimalMin("0.0") @DecimalMax("100.0") @JsonProperty("obstruction_partial_pct") Double obstructionPartialPct,
        @DecimalMin("0.0") @DecimalMax("100.0") @JsonProperty("obstruction_strong_pct") Double obstructionStrongPct,
        @DecimalMin("0.0") @DecimalMax("100.0") @JsonProperty("obstruction_critical_pct") Double obstructionCriticalPct,
        @DecimalMin("0.1") @JsonProperty("blockage_delta_cm") Double blockageDeltaCm,
        @JsonProperty("obstruction_from_level_sensor") Boolean obstructionFromLevelSensor
) {}
