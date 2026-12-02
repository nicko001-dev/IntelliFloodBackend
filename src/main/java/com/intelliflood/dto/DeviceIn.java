package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DeviceIn(
        @NotBlank @Size(min = 10, max = 512) String token,
        @Pattern(regexp = "^(android|ios|web)$") String platform,
        @JsonProperty("zone_id") Long zoneId
) {}
