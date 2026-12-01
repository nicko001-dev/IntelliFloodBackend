package com.intelliflood.dto;

import jakarta.validation.constraints.NotBlank;

public record DeviceUnregister(@NotBlank String token) {}
