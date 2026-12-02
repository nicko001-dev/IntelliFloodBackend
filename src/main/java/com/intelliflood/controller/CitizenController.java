package com.intelliflood.controller;

import com.intelliflood.dto.*;
import com.intelliflood.service.CitizenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Habitants")
public class CitizenController {

    private final CitizenService citizenService;

    public CitizenController(CitizenService citizenService) {
        this.citizenService = citizenService;
    }

    @PostMapping("/subscriptions")
    @Operation(summary = "S'inscrire aux alertes SMS (quartier + numéro)")
    public ResponseEntity<SubscriptionOut> subscribe(@Valid @RequestBody SubscriptionIn payload) {
        SubscriptionOut out = citizenService.subscribe(payload);
        return ResponseEntity.status(out.alreadySubscribed() ? HttpStatus.OK : HttpStatus.CREATED).body(out);
    }

    @PatchMapping("/subscriptions/{token}")
    @Operation(summary = "Changer de quartier")
    public ResponseEntity<SubscriptionOut> changeZone(@PathVariable String token, @Valid @RequestBody SubscriptionUpdate payload) {
        return ResponseEntity.ok(citizenService.changeZone(token, payload));
    }

    @DeleteMapping("/subscriptions/{token}")
    @Operation(summary = "Se désinscrire")
    public ResponseEntity<Void> unsubscribe(@PathVariable String token) {
        citizenService.unsubscribe(token);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/devices")
    @Operation(summary = "Enregistrer le jeton push (FCM) de l'appareil")
    public ResponseEntity<Void> registerDevice(@Valid @RequestBody DeviceIn payload) {
        citizenService.registerDevice(payload);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/devices/unregister")
    @Operation(summary = "Retirer le jeton push")
    public ResponseEntity<Void> unregisterDevice(@Valid @RequestBody DeviceUnregister payload) {
        citizenService.unregisterDevice(payload);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reports")
    @Operation(summary = "Signaler un point critique")
    public ResponseEntity<ReportOut> createReport(@Valid @RequestBody ReportIn payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(citizenService.createReport(payload));
    }

    @GetMapping("/reports")
    @Operation(summary = "Signalements vérifiés (paginé)")
    public ResponseEntity<PageResponse<ReportOut>> listVerifiedReports(
            @RequestParam(name = "zone_id", required = false) Long zoneId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(citizenService.listVerifiedReports(zoneId, page, size));
    }
}
