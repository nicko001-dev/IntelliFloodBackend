package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

public record ReportIn(
        @JsonProperty("zone_id") Long zoneId,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @NotBlank @Pattern(regexp = "^(debordement|canal_obstrue|route_inondee|autre)$") String category,
        @NotBlank @Size(min = 5, max = 1000) String description
) {}
