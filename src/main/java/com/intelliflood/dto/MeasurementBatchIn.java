package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record MeasurementBatchIn(
        @NotBlank @JsonProperty("point_code") String pointCode,
        @NotEmpty @Valid List<MeasurementIn> measurements
) {}
