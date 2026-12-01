package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubscriptionIn(
        @NotBlank String phone,
        @NotNull @JsonProperty("zone_id") Long zoneId
) {}
