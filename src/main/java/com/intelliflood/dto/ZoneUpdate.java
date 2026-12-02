package com.intelliflood.dto;

import jakarta.validation.constraints.*;

public record ZoneUpdate(
        @Size(min = 2, max = 120) String name,
        @Size(min = 2, max = 80) String commune,
        @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude
) {}
