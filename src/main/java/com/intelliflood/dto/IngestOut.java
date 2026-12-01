package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record IngestOut(
        MeasurementOut measurement,
        @JsonProperty("alert_level") String alertLevel,
        @JsonProperty("alert_id") Long alertId,
        List<String> reasons,
        @JsonProperty("state_updated") boolean stateUpdated
) {}
