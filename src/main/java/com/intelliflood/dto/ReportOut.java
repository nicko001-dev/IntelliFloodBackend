package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record ReportOut(
        Long id,
        @JsonProperty("zone_id") Long zoneId,
        Double latitude,
        Double longitude,
        String category,
        String description,
        String status,
        @JsonProperty("created_at") Instant createdAt
) {}
