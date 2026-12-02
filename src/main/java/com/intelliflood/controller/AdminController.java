package com.intelliflood.controller;

import com.intelliflood.dto.*;
import com.intelliflood.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Administration")
@SecurityRequirement(name = "AdminKeyAuth")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/zones")
    @Operation(summary = "Créer un quartier")
    public ResponseEntity<ZoneOut> createZone(@Valid @RequestBody ZoneCreate payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createZone(payload));
    }

    @PatchMapping("/zones/{zoneId}")
    @Operation(summary = "Modifier un quartier")
    public ResponseEntity<ZoneOut> updateZone(@PathVariable Long zoneId, @Valid @RequestBody ZoneUpdate payload) {
        return ResponseEntity.ok(adminService.updateZone(zoneId, payload));
    }

    @PostMapping("/points")
    @Operation(summary = "Créer un point de mesure")
    public ResponseEntity<PointCreated> createPoint(@Valid @RequestBody PointCreate payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createPoint(payload));
    }

    @PatchMapping("/points/{pointId}")
    @Operation(summary = "Modifier géométrie / seuils / état")
    public ResponseEntity<PointOut> updatePoint(@PathVariable Long pointId, @Valid @RequestBody PointUpdate payload) {
        return ResponseEntity.ok(adminService.updatePoint(pointId, payload));
    }

    @PostMapping("/points/{pointId}/calibrate")
    @Operation(summary = "Enregistrer D0 (canalisation propre)")
    public ResponseEntity<PointOut> calibrate(@PathVariable Long pointId, @Valid @RequestBody CalibrateIn payload) {
        return ResponseEntity.ok(adminService.calibrate(pointId, payload));
    }

    @PostMapping("/points/{pointId}/rotate-key")
    @Operation(summary = "Régénérer la clé d'API du capteur")
    public ResponseEntity<ApiKeyOut> rotateKey(@PathVariable Long pointId) {
        return ResponseEntity.ok(adminService.rotateKey(pointId));
    }

    @PostMapping("/alerts/{alertId}/resolve")
    @Operation(summary = "Clôturer manuellement une alerte")
    public ResponseEntity<AlertOut> resolveAlert(@PathVariable Long alertId) {
        return ResponseEntity.ok(adminService.resolveAlert(alertId));
    }

    @GetMapping("/reports")
    @Operation(summary = "Tous les signalements citoyens (paginé)")
    public ResponseEntity<PageResponse<ReportOut>> allReports(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(adminService.allReports(status, page, size));
    }

    @PatchMapping("/reports/{reportId}")
    @Operation(summary = "Vérifier / rejeter un signalement")
    public ResponseEntity<ReportOut> updateReport(@PathVariable Long reportId, @Valid @RequestBody ReportStatusUpdate payload) {
        return ResponseEntity.ok(adminService.updateReport(reportId, payload));
    }

    @PostMapping("/ai/preview")
    @Operation(summary = "Tester les messages IA sur un scénario")
    public ResponseEntity<AiPreviewOut> aiPreview(@Valid @RequestBody AiPreviewIn payload) {
        return ResponseEntity.ok(adminService.aiPreview(payload));
    }

    @PostMapping("/notifications/test-sms")
    @Operation(summary = "Envoyer un SMS de test")
    public ResponseEntity<Map<String, Object>> testSms(@Valid @RequestBody TestSmsIn payload) {
        return ResponseEntity.ok(adminService.testSms(payload));
    }

    @GetMapping("/notifications")
    @Operation(summary = "Journal des notifications (paginé)")
    public ResponseEntity<PageResponse<NotificationLogOut>> notificationLog(
            @RequestParam(name = "alert_id", required = false) Long alertId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(adminService.notificationLog(alertId, page, size));
    }

    @GetMapping("/stats/latency")
    @Operation(summary = "Délai mesure reçue -> première notification")
    public ResponseEntity<LatencyStats> latency(@RequestParam(defaultValue = "100") @Min(1) @Max(1000) int limit) {
        return ResponseEntity.ok(adminService.latency(limit));
    }

    @GetMapping("/stats/overview")
    @Operation(summary = "Compteurs d'administration")
    public ResponseEntity<Map<String, Long>> overview() {
        return ResponseEntity.ok(adminService.overview());
    }
}
