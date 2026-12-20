package com.incidentpulse.controller;

import com.incidentpulse.dto.CreateIncidentRequest;
import com.incidentpulse.dto.MetricsResponse;
import com.incidentpulse.dto.UpdateStatusRequest;
import com.incidentpulse.model.Incident;
import com.incidentpulse.service.AiAnalysisService;
import com.incidentpulse.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class IncidentController {

    private final IncidentService incidentService;
    private final AiAnalysisService aiService;

    public IncidentController(IncidentService incidentService, AiAnalysisService aiService) {
        this.incidentService = incidentService;
        this.aiService = aiService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "incidentpulse-backend",
                "aiMode", aiService.isGeminiEnabled() ? "gemini-live" : "smart-fallback"
        );
    }

    @GetMapping("/metrics")
    public MetricsResponse metrics() {
        return incidentService.getMetrics();
    }

    @GetMapping("/incidents")
    public List<Incident> listIncidents(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status
    ) {
        return incidentService.listIncidents(search, severity, status);
    }

    @PostMapping("/incidents")
    public ResponseEntity<Incident> createIncident(@Valid @RequestBody CreateIncidentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.createIncident(request));
    }

    @PatchMapping("/incidents/{id}/status")
    public Incident updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request) {
        return incidentService.updateStatus(id, request.status());
    }

    @PostMapping("/incidents/{id}/postmortem")
    public Incident generatePostmortem(@PathVariable Long id) {
        return incidentService.generatePostmortem(id);
    }

    @DeleteMapping("/incidents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteIncident(@PathVariable Long id) {
        incidentService.deleteIncident(id);
    }
}
