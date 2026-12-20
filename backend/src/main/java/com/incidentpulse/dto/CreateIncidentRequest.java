package com.incidentpulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateIncidentRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 140, message = "Title must be between 5 and 140 characters")
        String title,

        @NotBlank(message = "Service name is required")
        @Size(min = 2, max = 80, message = "Service name must be between 2 and 80 characters")
        String service,

        @NotBlank(message = "Environment is required")
        String environment,

        @NotBlank(message = "Error log or incident description is required")
        @Size(min = 15, max = 10000, message = "Log snippet must be between 15 and 10,000 characters")
        String rawLog
) {}
