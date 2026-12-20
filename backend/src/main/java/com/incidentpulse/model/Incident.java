package com.incidentpulse.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "incidents")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(nullable = false, length = 80)
    private String service;

    @Column(nullable = false, length = 40)
    private String environment;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawLog;

    @Column(nullable = false, length = 12)
    private String severity; // SEV-1 | SEV-2 | SEV-3 | SEV-4

    @Column(nullable = false, length = 24)
    private String status; // OPEN | INVESTIGATING | MITIGATED | RESOLVED

    @Column(columnDefinition = "TEXT")
    private String rootCause;

    private Integer confidence;

    @Column(length = 400)
    private String affectedComponents;

    @Column(columnDefinition = "TEXT")
    private String mitigationSteps; // newline-separated

    @Column(columnDefinition = "TEXT")
    private String slackUpdate;

    @Column(columnDefinition = "TEXT")
    private String postmortemMarkdown;

    @Column(length = 24)
    private String aiProvider; // gemini-live | smart-fallback

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) this.status = "OPEN";
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getService() { return service; }
    public void setService(String service) { this.service = service; }

    public String getEnvironment() { return environment; }
    public void setEnvironment(String environment) { this.environment = environment; }

    public String getRawLog() { return rawLog; }
    public void setRawLog(String rawLog) { this.rawLog = rawLog; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRootCause() { return rootCause; }
    public void setRootCause(String rootCause) { this.rootCause = rootCause; }

    public Integer getConfidence() { return confidence; }
    public void setConfidence(Integer confidence) { this.confidence = confidence; }

    public String getAffectedComponents() { return affectedComponents; }
    public void setAffectedComponents(String affectedComponents) { this.affectedComponents = affectedComponents; }

    public String getMitigationSteps() { return mitigationSteps; }
    public void setMitigationSteps(String mitigationSteps) { this.mitigationSteps = mitigationSteps; }

    public String getSlackUpdate() { return slackUpdate; }
    public void setSlackUpdate(String slackUpdate) { this.slackUpdate = slackUpdate; }

    public String getPostmortemMarkdown() { return postmortemMarkdown; }
    public void setPostmortemMarkdown(String postmortemMarkdown) { this.postmortemMarkdown = postmortemMarkdown; }

    public String getAiProvider() { return aiProvider; }
    public void setAiProvider(String aiProvider) { this.aiProvider = aiProvider; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
