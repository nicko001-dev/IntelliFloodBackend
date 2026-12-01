package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record LatencyStats(
        int count,
        @JsonProperty("avg_ms") Double avgMs,
        @JsonProperty("min_ms") Integer minMs,
        @JsonProperty("max_ms") Integer maxMs,
        @JsonProperty("p95_ms") Double p95Ms,
        List<Map<String, Object>> recent
) {}
