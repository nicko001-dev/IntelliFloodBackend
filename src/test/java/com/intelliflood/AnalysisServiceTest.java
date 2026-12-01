package com.intelliflood;

import com.intelliflood.enums.AlertLevel;
import com.intelliflood.enums.ObstructionClass;
import com.intelliflood.exception.UnprocessableException;
import com.intelliflood.service.AnalysisService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnalysisServiceTest {

    private final AnalysisService service = new AnalysisService();

    private AnalysisService.PointConfig cfg() {
        return new AnalysisService.PointConfig(
                100.0, 120.0, 120.0,
                50.0, 80.0, 2.0, 10.0,
                20.0, 50.0, 80.0, 10.0, false
        );
    }

    @Test
    void filterReadingsDropsOutliersAndOutOfRange() {
        var res = service.filterReadings(List.of(70.1, 70.4, 69.8, 250.0, 500.0, 1.0, 70.2));
        assertEquals(4, res.keptCount());
        assertEquals(70.12, res.distanceCm(), 0.05);
    }

    @Test
    void filterReadingsThrows422WhenEmptyOrInvalid() {
        assertThrows(UnprocessableException.class, () -> service.filterReadings(List.of(0.5, 450.0)));
    }

    @Test
    void evaluateTriggersCombinedRedRule() {
        // Water at 60% (orange), obstruction at 60% (forte) => rouge
        var ev = service.evaluate(cfg(), 60.0, null, 60.0, null);
        assertEquals(AlertLevel.ORANGE.getValue(), ev.waterLevel());
        assertEquals(ObstructionClass.FORTE.getValue(), ev.obstructionClass());
        assertEquals(AlertLevel.ROUGE.getValue(), ev.level());
    }

    @Test
    void computeRiseRateLinearRegression() {
        Instant t0 = Instant.parse("2026-12-01T10:00:00Z");
        var history = List.of(
                new AnalysisService.HistorySample(t0, 10.0),
                new AnalysisService.HistorySample(t0.plusSeconds(60), 13.0)
        );
        Double rate = service.computeRiseRate(t0.plusSeconds(120), 16.0, history, 5.0);
        assertNotNull(rate);
        assertEquals(3.0, rate, 0.01);
    }
}
