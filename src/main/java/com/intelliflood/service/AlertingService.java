package com.intelliflood.service;

import com.intelliflood.config.IntelliFloodProperties;
import com.intelliflood.entity.Alert;
import com.intelliflood.entity.Measurement;
import com.intelliflood.entity.MeasurementPoint;
import com.intelliflood.enums.AlertLevel;
import com.intelliflood.enums.AlertStatus;
import com.intelliflood.repository.AlertRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class AlertingService {

    private final AlertRepository alertRepo;
    private final MessageGuardrails guardrails;
    private final IntelliFloodProperties props;

    public AlertingService(AlertRepository alertRepo, MessageGuardrails guardrails, IntelliFloodProperties props) {
        this.alertRepo = alertRepo;
        this.guardrails = guardrails;
        this.props = props;
    }

    public Alert updateAlertState(MeasurementPoint point, Measurement m, AnalysisService.Evaluation ev) {
        Instant now = Instant.now();
        AlertLevel newLevel = AlertLevel.fromValue(ev.level());
        List<Alert> openAlerts = alertRepo.findByPointIdAndStatus(point.getId(), AlertStatus.OPEN.getValue());

        if (newLevel == AlertLevel.VERT) {
            for (Alert a : openAlerts) {
                a.setStatus(AlertStatus.RESOLVED.getValue());
                a.setResolvedAt(now);
            }
            return null;
        }

        for (Alert a : openAlerts) {
            if (AlertLevel.fromValue(a.getLevel()) == newLevel) {
                return null;
            }
            a.setStatus(AlertStatus.RESOLVED.getValue());
            a.setResolvedAt(now);
        }
        if (openAlerts.stream().anyMatch(a -> AlertLevel.fromValue(a.getLevel()).getRank() > newLevel.getRank())) {
            return null;
        }

        Instant since = now.minusSeconds(props.getAlertCooldownSeconds());
        var recent = alertRepo.findTopByPointIdAndLevelAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(
                point.getId(), newLevel.getValue(), since);
        if (recent.isPresent()) {
            Alert r = recent.get();
            r.setStatus(AlertStatus.OPEN.getValue());
            r.setResolvedAt(null);
            return null;
        }

        Alert alert = new Alert();
        alert.setPoint(point);
        alert.setMeasurementId(m.getId());
        alert.setLevel(newLevel.getValue());
        alert.setStatus(AlertStatus.OPEN.getValue());
        alert.setReason(ev.reasons().isEmpty() ? "niveau " + newLevel.getValue() : String.join("; ", ev.reasons()));
        alert.setCreatedAt(now);
        alert.setWaterHeightCm(ev.waterHeightCm());
        alert.setWaterLevelPct(ev.waterLevelPct());
        alert.setRiseRateCmMin(ev.riseRateCmMin());
        alert.setObstructionPct(ev.obstructionPct());
        alert.setObstructionClass(ev.obstructionClass());
        alert.setBlockageDetected(ev.blockageDetected());
        alert.setMeasurementReceivedAt(m.getReceivedAt());

        var z = point.getZone();
        var ctx = new MessageGuardrails.AlertContext(
                z.getName(), z.getCommune(), point.getName(), alert.getLevel(),
                alert.getWaterLevelPct(), alert.getWaterHeightCm(), alert.getRiseRateCmMin(),
                alert.getObstructionPct(), alert.getObstructionClass(), alert.isBlockageDetected()
        );
        var msgs = guardrails.fallbackMessages(ctx);
        alert.setMessageResidents(msgs.habitants());
        alert.setMessageOnpc(msgs.onpc());
        alert.setMessageSource("fallback");
        return alertRepo.save(alert);
    }
}
