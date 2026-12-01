package com.intelliflood.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TestSmsIn(
        @NotBlank String phone,
        @NotBlank @Size(max = 160) String message
) {}
