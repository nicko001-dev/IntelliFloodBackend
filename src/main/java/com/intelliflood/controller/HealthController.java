package com.intelliflood.controller;

import com.intelliflood.service.RealtimeWebSocketHandler;
import jakarta.persistence.EntityManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final EntityManager em;
    private final RealtimeWebSocketHandler wsHandler;

    public HealthController(EntityManager em, RealtimeWebSocketHandler wsHandler) {
        this.em = em;
        this.wsHandler = wsHandler;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        em.createNativeQuery("SELECT 1").getSingleResult();
        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "version", "1.0.0",
                "database", "ok",
                "websocket_clients", wsHandler.getClientCount()
        ));
    }
}
