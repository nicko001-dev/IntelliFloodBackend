package com.intelliflood.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

public record DashboardOut(
        @JsonProperty("generated_at") Instant generatedAt,
        Summary summary,
        List<PointOut> points,
        @JsonProperty("open_alerts") List<AlertOut> openAlerts
) {
    public record Summary(
            @JsonProperty("total_points") int totalPoints,
            int rouge,
            int orange,
            int vert,
            int offline,
            @JsonProperty("open_alerts") int openAlerts
    ) {}
}
