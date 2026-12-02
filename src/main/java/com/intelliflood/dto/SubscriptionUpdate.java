package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record SubscriptionUpdate(@NotNull @JsonProperty("zone_id") Long zoneId) {}
