package com.intelliflood.controller;

import com.intelliflood.dto.*;
import com.intelliflood.service.PublicQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Application mobile")
public class PublicController {

    private final PublicQueryService publicService;

    public PublicController(PublicQueryService publicService) {
        this.publicService = publicService;
    }

    @GetMapping("/zones")
    @Operation(summary = "Quartiers disponibles (paginé)")
    public ResponseEntity<PageResponse<ZoneOut>> listZones(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(publicService.listZones(page, size));
    }

    @GetMapping("/zones/{zoneId}")
    @Operation(summary = "Détail d'un quartier")
    public ResponseEntity<ZoneOut> getZone(@PathVariable Long zoneId) {
        return ResponseEntity.ok(publicService.getZone(zoneId));
    }

    @GetMapping("/points")
    @Operation(summary = "Points de mesure et état courant (paginé)")
    public ResponseEntity<PageResponse<PointOut>> listPoints(
            @RequestParam(name = "zone_id", required = false) Long zoneId,
            @RequestParam(required = false) String level,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(publicService.listPoints(zoneId, level, page, size));
    }

    @GetMapping("/points/geojson")
    @Operation(summary = "Points au format GeoJSON (carte)")
    public ResponseEntity<Map<String, Object>> pointsGeojson(@RequestParam(name = "zone_id", required = false) Long zoneId) {
        return ResponseEntity.ok(publicService.pointsGeojson(zoneId));
    }

    @GetMapping("/points/{pointId}")
    @Operation(summary = "Détail d'un point")
    public ResponseEntity<PointOut> getPoint(@PathVariable Long pointId) {
        return ResponseEntity.ok(publicService.getPoint(pointId));
    }

    @GetMapping("/points/{pointId}/measurements")
    @Operation(summary = "Dernières mesures d'un point (paginé)")
    public ResponseEntity<PageResponse<MeasurementOut>> pointMeasurements(
            @PathVariable Long pointId,
            @RequestParam(required = false) Instant since,
            @RequestParam(required = false) Instant until,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(publicService.pointMeasurements(pointId, since, until, page, size));
    }

    @GetMapping("/points/{pointId}/history")
    @Operation(summary = "Historique agrégé pour le graphique")
    public ResponseEntity<List<HistoryBucket>> pointHistory(
            @PathVariable Long pointId,
            @RequestParam(defaultValue = "24") @Min(1) @Max(168) int hours,
            @RequestParam(name = "bucket_minutes", defaultValue = "10") @Min(1) @Max(360) int bucketMinutes
    ) {
        return ResponseEntity.ok(publicService.pointHistory(pointId, hours, bucketMinutes));
    }

    @GetMapping("/alerts")
    @Operation(summary = "Liste des alertes (paginé)")
    public ResponseEntity<PageResponse<AlertOut>> listAlerts(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String level,
            @RequestParam(name = "zone_id", required = false) Long zoneId,
            @RequestParam(name = "point_id", required = false) Long pointId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(publicService.listAlerts(status, level, zoneId, pointId, page, size));
    }

    @GetMapping("/alerts/{alertId}")
    @Operation(summary = "Détail d'une alerte")
    public ResponseEntity<AlertOut> getAlert(@PathVariable Long alertId) {
        return ResponseEntity.ok(publicService.getAlert(alertId));
    }

    @GetMapping("/stats/summary")
    @Operation(summary = "Compteurs globaux pour l'écran Accueil")
    public ResponseEntity<Map<String, Object>> summary() {
        return ResponseEntity.ok(publicService.summary());
    }
}
