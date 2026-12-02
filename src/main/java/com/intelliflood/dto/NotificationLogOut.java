package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record NotificationLogOut(
        Long id,
        @JsonProperty("alert_id") Long alertId,
        String channel,
        String recipient,
        String provider,
        String status,
        String error,
        @JsonProperty("created_at") Instant createdAt
) {}
