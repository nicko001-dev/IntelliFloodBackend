package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record MeasurementIn(
        @NotBlank @JsonProperty("point_code") String pointCode,
        @DecimalMin("2.0") @DecimalMax("400.0") @JsonProperty("distance_cm") Double distanceCm,
        @JsonProperty("readings_cm") List<Double> readingsCm,
        @DecimalMin("2.0") @DecimalMax("400.0") @JsonProperty("distance_aval_cm") Double distanceAvalCm,
        @DecimalMin("2.0") @DecimalMax("400.0") @JsonProperty("obstruction_distance_cm") Double obstructionDistanceCm,
        @JsonProperty("measured_at") Instant measuredAt,
        Boolean simulated
) {}
