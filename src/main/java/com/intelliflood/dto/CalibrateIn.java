package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

public record CalibrateIn(
        @DecimalMin("2.0") @DecimalMax("400.0") @JsonProperty("d0_cm") Double d0Cm,
        @JsonProperty("use_latest_measurement") Boolean useLatestMeasurement
) {}
