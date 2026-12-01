package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record HistoryBucket(
        @JsonProperty("bucket_start") Instant bucketStart,
        @JsonProperty("avg_height_cm") Double avgHeightCm,
        @JsonProperty("max_height_cm") Double maxHeightCm,
        @JsonProperty("avg_level_pct") Double avgLevelPct,
        @JsonProperty("max_level_pct") Double maxLevelPct,
        @JsonProperty("max_obstruction_pct") Double maxObstructionPct,
        @JsonProperty("max_rise_rate_cm_min") Double maxRiseRateCmMin,
        int samples
) {}
