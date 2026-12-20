package com.incidentpulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateStatusRequest(
        @NotBlank(message = "Status is required")
        @Pattern(
                regexp = "OPEN|INVESTIGATING|MITIGATED|RESOLVED",
                message = "Status must be OPEN, INVESTIGATING, MITIGATED, or RESOLVED"
        )
        String status
) {}
