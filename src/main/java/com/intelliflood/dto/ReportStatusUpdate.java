package com.intelliflood.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ReportStatusUpdate(@NotBlank @Pattern(regexp = "^(new|verified|rejected)$") String status) {}
