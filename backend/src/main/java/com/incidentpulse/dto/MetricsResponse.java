package com.incidentpulse.dto;

import java.util.Map;

public record MetricsResponse(
        long totalIncidents,
        long openIncidents,
        long criticalOpen,
        long resolvedIncidents,
        long geminiAnalyzed,
        Map<String, Long> severityBreakdown
) {}
