package com.intelliflood.service;

import com.intelliflood.dto.AlertOut;
import com.intelliflood.dto.DashboardOut;
import com.intelliflood.dto.PointOut;
import com.intelliflood.entity.MeasurementPoint;
import com.intelliflood.enums.AlertLevel;
import com.intelliflood.enums.Connectivity;
import com.intelliflood.enums.ObstructionClass;
import com.intelliflood.exception.InternalErrorException;
import com.intelliflood.repository.AlertRepository;
import com.intelliflood.repository.MeasurementPointRepository;
import com.intelliflood.transformer.AlertTransformer;
import com.intelliflood.transformer.PointTransformer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AuthorityService {

    private final MeasurementPointRepository pointRepo;
    private final AlertRepository alertRepo;
    private final PointTransformer pointTransformer;
    private final AlertTransformer alertTransformer;

    public AuthorityService(
            MeasurementPointRepository pointRepo,
            AlertRepository alertRepo,
            PointTransformer pointTransformer,
            AlertTransformer alertTransformer
    ) {
        this.pointRepo = pointRepo;
        this.alertRepo = alertRepo;
        this.pointTransformer = pointTransformer;
        this.alertTransformer = alertTransformer;
    }

    public DashboardOut dashboard() {
        try {
            List<MeasurementPoint> points = pointRepo.findAllActiveWithZone().stream()
                    .sorted(Comparator
                            .comparingInt((MeasurementPoint p) -> -AlertLevel.fromValue(p.getCurrentLevel()).getRank())
                            .thenComparingInt(p -> {
                                ObstructionClass oc = ObstructionClass.fromValue(p.getObstructionClass());
                                return -(oc != null ? oc.getRank() : 0);
                            })
                            .thenComparingDouble(p -> -(p.getRiseRateCmMin() != null ? p.getRiseRateCmMin() : 0.0))
                            .thenComparingDouble(p -> -(p.getWaterLevelPct() != null ? p.getWaterLevelPct() : 0.0))
                            .thenComparing(MeasurementPoint::getName))
                    .toList();

            List<PointOut> pointOuts = points.stream().map(pointTransformer::toOut).toList();
            List<AlertOut> openAlerts = alertRepo.findOpenWithPointAndZone().stream()
                    .map(alertTransformer::toOut).toList();

            int rouge = (int) points.stream().filter(p -> "rouge".equals(p.getCurrentLevel())).count();
            int orange = (int) points.stream().filter(p -> "orange".equals(p.getCurrentLevel())).count();
            int vert = (int) points.stream().filter(p -> "vert".equals(p.getCurrentLevel())).count();
            int offline = (int) pointOuts.stream().filter(p -> Connectivity.OFFLINE.getValue().equals(p.connectivity())).count();

            return new DashboardOut(
                    Instant.now(),
                    new DashboardOut.Summary(points.size(), rouge, orange, vert, offline, openAlerts.size()),
                    pointOuts,
                    openAlerts
            );
        } catch (Exception ex) {
            throw new InternalErrorException("Erreur lors de la génération du tableau de bord", ex);
        }
    }
}
