package com.intelliflood.controller;

import com.intelliflood.dto.BatchIngestOut;
import com.intelliflood.dto.IngestOut;
import com.intelliflood.dto.MeasurementBatchIn;
import com.intelliflood.dto.MeasurementIn;
import com.intelliflood.service.IngestionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/measurements")
public class SensorController {

    private final IngestionService ingestionService;

    public SensorController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping
    public ResponseEntity<IngestOut> postMeasurement(
            @Valid @RequestBody MeasurementIn payload,
            @RequestHeader(value = "X-API-Key", required = false) String apiKey
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ingestionService.ingestHttp(payload, apiKey));
    }

    @PostMapping("/batch")
    public ResponseEntity<BatchIngestOut> postBatch(
            @Valid @RequestBody MeasurementBatchIn payload,
            @RequestHeader(value = "X-API-Key", required = false) String apiKey
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ingestionService.ingestBatchHttp(payload, apiKey));
    }
}
