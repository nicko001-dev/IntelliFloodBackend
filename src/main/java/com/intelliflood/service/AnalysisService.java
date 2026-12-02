package com.intelliflood.service;

import com.intelliflood.entity.MeasurementPoint;
import com.intelliflood.enums.AlertLevel;
import com.intelliflood.enums.ObstructionClass;
import com.intelliflood.exception.UnprocessableException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class AnalysisService {

    public static final double SENSOR_MIN_CM = 2.0;
    public static final double SENSOR_MAX_CM = 400.0;

    public record PointConfig(
            double canalDepthCm,
            double sensorHeightCm,
            double d0Cm,
            double orangePct,
            double redPct,
            double fastRiseCmMin,
            double fastRiseMinPct,
            double obstructionPartialPct,
            double obstructionStrongPct,
            double obstructionCriticalPct,
            double blockageDeltaCm,
            boolean obstructionFromLevelSensor
    ) {
        public static PointConfig fromPoint(MeasurementPoint p) {
            return new PointConfig(
                    p.getCanalDepthCm(),
                    p.getSensorHeightCm(),
                    p.getD0Cm() != null ? p.getD0Cm() : p.getSensorHeightCm(),
                    p.getOrangePct(),
                    p.getRedPct(),
                    p.getFastRiseCmMin(),
                    p.getFastRiseMinPct(),
                    p.getObstructionPartialPct(),
                    p.getObstructionStrongPct(),
                    p.getObstructionCriticalPct(),
                    p.getBlockageDeltaCm(),
                    p.isObstructionFromLevelSensor()
            );
        }
    }

    public record FilterResult(double distanceCm, int keptCount) {}

    public record HistorySample(Instant measuredAt, double waterHeightCm) {}

    public record Evaluation(
            double distanceCm,
            double waterHeightCm,
            double waterLevelPct,
            Double riseRateCmMin,
            Double obstructionPct,
            String obstructionClass,
            boolean blockageDetected,
            String waterLevel,
            String level,
            List<String> reasons
    ) {}

    public FilterResult filterReadings(List<Double> readings) {
        try {
            List<Double> valid = new ArrayList<>();
            if (readings != null) {
                for (Double r : readings) {
                    if (r != null && Double.isFinite(r) && r >= SENSOR_MIN_CM && r <= SENSOR_MAX_CM) {
                        valid.add(r);
                    }
                }
            }
            if (valid.isEmpty()) {
                throw new UnprocessableException("Aucune lecture valide (plage capteur 2–400 cm)");
            }
            double med = median(valid);
            List<Double> absDevs = valid.stream().map(v -> Math.abs(v - med)).toList();
            double mad = median(absDevs);
            double tolerance = Math.max(3.0 * 1.4826 * mad, 2.0);
            List<Double> kept = valid.stream().filter(v -> Math.abs(v - med) <= tolerance).toList();
            double mean = kept.stream().mapToDouble(Double::doubleValue).average().orElse(med);
            return new FilterResult(round(mean, 2), kept.size());
        } catch (UnprocessableException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnprocessableException("Lectures capteur invalides");
        }
    }

    public double waterHeightCm(PointConfig cfg, double distanceCm) {
        return round(Math.max(0.0, cfg.sensorHeightCm() - distanceCm), 2);
    }

    public double waterLevelPct(PointConfig cfg, double heightCm) {
        return round(heightCm / cfg.canalDepthCm() * 100.0, 1);
    }

    public Double computeRiseRate(Instant now, double heightCm, List<HistorySample> history, double windowMinutes) {
        List<HistorySample> points = new ArrayList<>();
        double maxSec = windowMinutes * 60.0;
        for (HistorySample s : history) {
            double diff = Duration.between(s.measuredAt(), now).toMillis() / 1000.0;
            if (diff > 0 && diff <= maxSec) {
                points.add(s);
            }
        }
        points.add(new HistorySample(now, heightCm));
        if (points.size() < 2) return null;

        Instant t0 = points.stream().map(HistorySample::measuredAt).min(Instant::compareTo).orElse(now);
        double[] xs = new double[points.size()];
        double[] ys = new double[points.size()];
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        for (int i = 0; i < points.size(); i++) {
            xs[i] = Duration.between(t0, points.get(i).measuredAt()).toMillis() / 60000.0;
            ys[i] = points.get(i).waterHeightCm();
            if (xs[i] < minX) minX = xs[i];
            if (xs[i] > maxX) maxX = xs[i];
        }
        if ((maxX - minX) * 60.0 < 15.0) return null;

        double meanX = avg(xs);
        double meanY = avg(ys);
        double denom = 0.0;
        double num = 0.0;
        for (int i = 0; i < xs.length; i++) {
            double dx = xs[i] - meanX;
            denom += dx * dx;
            num += dx * (ys[i] - meanY);
        }
        if (denom == 0.0) return null;
        return round(num / denom, 2);
    }

    public double obstructionRatePct(PointConfig cfg, double distanceCm) {
        double rate = (cfg.d0Cm() - distanceCm) / cfg.canalDepthCm() * 100.0;
        return round(Math.min(100.0, Math.max(0.0, rate)), 1);
    }

    public ObstructionClass classifyObstruction(PointConfig cfg, double ratePct) {
        if (ratePct > cfg.obstructionCriticalPct()) return ObstructionClass.CRITIQUE;
        if (ratePct >= cfg.obstructionStrongPct()) return ObstructionClass.FORTE;
        if (ratePct >= cfg.obstructionPartialPct()) return ObstructionClass.PARTIELLE;
        return ObstructionClass.LIBRE;
    }

    public boolean detectBlockage(PointConfig cfg, double upstreamHeightCm, Double downstreamHeightCm) {
        if (downstreamHeightCm == null) return false;
        return upstreamHeightCm > 0 && (upstreamHeightCm - downstreamHeightCm) >= cfg.blockageDeltaCm();
    }

    public AlertLevel classifyWaterLevel(PointConfig cfg, double pct, Double riseRate) {
        if (pct > cfg.redPct()) return AlertLevel.ROUGE;
        if (pct >= cfg.orangePct()) return AlertLevel.ORANGE;
        if (riseRate != null && riseRate >= cfg.fastRiseCmMin() && pct >= cfg.fastRiseMinPct()) {
            return AlertLevel.ORANGE;
        }
        return AlertLevel.VERT;
    }

    public Evaluation evaluate(PointConfig cfg, double distanceCm, Double distanceAvalCm, Double obstructionDistanceCm, Double riseRateCmMin) {
        double height = waterHeightCm(cfg, distanceCm);
        double pct = waterLevelPct(cfg, height);
        AlertLevel waterLevel = classifyWaterLevel(cfg, pct, riseRateCmMin);
        List<String> reasons = new ArrayList<>();

        if (pct > cfg.redPct()) {
            reasons.add(String.format("niveau d'eau à %.0f %% de la hauteur utile (seuil rouge : %.0f %%)", pct, cfg.redPct()));
        } else if (pct >= cfg.orangePct()) {
            reasons.add(String.format("niveau d'eau à %.0f %% de la hauteur utile (seuil orange : %.0f %%)", pct, cfg.orangePct()));
        } else if (waterLevel == AlertLevel.ORANGE && riseRateCmMin != null) {
            reasons.add(String.format("montée rapide de l'eau (%.1f cm/min)", riseRateCmMin));
        }

        Double obstructionPct = null;
        ObstructionClass obstructionCls = null;
        if (obstructionDistanceCm != null) {
            obstructionPct = obstructionRatePct(cfg, obstructionDistanceCm);
        } else if (cfg.obstructionFromLevelSensor()) {
            obstructionPct = obstructionRatePct(cfg, distanceCm);
        }
        if (obstructionPct != null) {
            obstructionCls = classifyObstruction(cfg, obstructionPct);
        }

        boolean blockage = false;
        if (distanceAvalCm != null) {
            blockage = detectBlockage(cfg, height, waterHeightCm(cfg, distanceAvalCm));
        }
        if (blockage) {
            reasons.add("blocage détecté : l'eau s'accumule en amont par rapport à l'aval");
            if (obstructionCls == null || obstructionCls == ObstructionClass.LIBRE) {
                obstructionCls = ObstructionClass.PARTIELLE;
            }
        }

        if ((obstructionCls == ObstructionClass.FORTE || obstructionCls == ObstructionClass.CRITIQUE) && obstructionPct != null) {
            reasons.add(String.format("obstruction %s (%.0f %%)", obstructionCls.getValue(), obstructionPct));
        }

        AlertLevel level = waterLevel;
        if (waterLevel == AlertLevel.ORANGE && (obstructionCls == ObstructionClass.FORTE || obstructionCls == ObstructionClass.CRITIQUE)) {
            level = AlertLevel.ROUGE;
            reasons.add("règle combinée : obstruction forte + niveau orange => alerte rouge");
        }

        return new Evaluation(
                distanceCm,
                height,
                pct,
                riseRateCmMin,
                obstructionPct,
                obstructionCls != null ? obstructionCls.getValue() : null,
                blockage,
                waterLevel.getValue(),
                level.getValue(),
                reasons
        );
    }

    private static double median(List<Double> values) {
        List<Double> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int n = sorted.size();
        if (n % 2 == 1) return sorted.get(n / 2);
        return (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    private static double avg(double[] arr) {
        double sum = 0.0;
        for (double v : arr) sum += v;
        return sum / arr.length;
    }

    private static double round(double value, int places) {
        double factor = Math.pow(10, places);
        return Math.round(value * factor) / factor;
    }
}
