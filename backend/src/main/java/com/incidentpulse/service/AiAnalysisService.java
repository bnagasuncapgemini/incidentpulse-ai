package com.incidentpulse.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.incidentpulse.model.Incident;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class AiAnalysisService {

    @Value("${ai.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${ai.gemini.model:gemini-2.5-flash}")
    private String geminiModel;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestClient restClient = RestClient.create();

    public record TriageResult(
            String severity,
            String rootCause,
            int confidence,
            String affectedComponents,
            String mitigationSteps,
            String slackUpdate,
            String aiProvider
    ) {}

    public boolean isGeminiEnabled() {
        return geminiApiKey != null && !geminiApiKey.isBlank();
    }

    public TriageResult analyzeIncident(String title, String service, String environment, String rawLog) {
        if (isGeminiEnabled()) {
            try {
                return callGeminiTriage(title, service, environment, rawLog);
            } catch (Exception ignored) {
                // Gracefully fall back to deterministic SRE analyzer
            }
        }
        return runFallbackTriage(title, service, environment, rawLog);
    }

    public String generatePostmortem(Incident incident) {
        if (isGeminiEnabled()) {
            try {
                return callGeminiPostmortem(incident);
            } catch (Exception ignored) {
                // Gracefully fall back to structured template
            }
        }
        return buildFallbackPostmortem(incident);
    }

    private TriageResult callGeminiTriage(String title, String service, String env, String rawLog) throws Exception {
        String prompt = """
                You are a Senior Site Reliability Engineer. Analyze the production incident below and respond ONLY with a valid JSON object (no markdown fences) containing these exact keys:
                - "severity": one of "SEV-1", "SEV-2", "SEV-3", "SEV-4"
                - "rootCause": 2 concise sentences explaining the most likely technical root cause
                - "confidence": integer from 50 to 98
                - "affectedComponents": comma-separated list of 2-4 impacted components
                - "mitigationSteps": array of 4 concise actionable remediation steps
                - "slackUpdate": 1-2 sentence stakeholder status message ready to paste in Slack

                Title: %s
                Service: %s
                Environment: %s
                Raw Log:
                %s
                """.formatted(title, service, env, rawLog);

        String rawText = invokeGemini(prompt);
        String cleaned = rawText.replaceAll("(?s)^```json\\s*", "")
                .replaceAll("(?s)^```\\s*", "")
                .replaceAll("(?s)\\s*```$", "")
                .trim();

        JsonNode json = objectMapper.readTree(cleaned);
        StringBuilder steps = new StringBuilder();
        if (json.has("mitigationSteps") && json.get("mitigationSteps").isArray()) {
            for (JsonNode step : json.get("mitigationSteps")) {
                if (!steps.isEmpty()) steps.append("\n");
                steps.append(step.asText());
            }
        }
        return new TriageResult(
                json.path("severity").asText("SEV-2"),
                json.path("rootCause").asText("Requires deeper trace correlation."),
                json.path("confidence").asInt(82),
                json.path("affectedComponents").asText(service + ", Upstream API"),
                steps.isEmpty() ? "Inspect recent deployments\nCheck service health metrics" : steps.toString(),
                json.path("slackUpdate").asText("Investigating issue on " + service + "."),
                "gemini-live"
        );
    }

    private String callGeminiPostmortem(Incident inc) throws Exception {
        String prompt = """
                Write a concise, blameless SRE postmortem in clean Markdown for the following incident.
                Include sections: Executive Summary, Impact, Root Cause Analysis, Timeline, Action Items, and Lessons Learned.

                Incident ID: INC-%d
                Title: %s
                Service: %s (%s)
                Severity: %s
                Status: %s
                Root Cause: %s
                Mitigation Steps: %s
                Log Excerpt: %s
                """.formatted(
                inc.getId(), inc.getTitle(), inc.getService(), inc.getEnvironment(),
                inc.getSeverity(), inc.getStatus(), inc.getRootCause(),
                inc.getMitigationSteps(), inc.getRawLog()
        );
        return invokeGemini(prompt);
    }

    private String invokeGemini(String prompt) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent?key=" + geminiApiKey;
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("temperature", 0.25, "maxOutputTokens", 700)
        );
        String response = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        JsonNode root = objectMapper.readTree(response);
        return root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
    }

    private TriageResult runFallbackTriage(String title, String service, String env, String rawLog) {
        String lower = (title + " " + rawLog).toLowerCase();
        boolean isProd = env.equalsIgnoreCase("production") || env.equalsIgnoreCase("prod");

        if (lower.contains("hikari") || lower.contains("connection pool") || lower.contains("timeout acquiring")) {
            return new TriageResult(
                    isProd ? "SEV-1" : "SEV-3",
                    "Database connection pool saturation (HikariCP exhausted). Long-running queries, missing DB indexes, or an unclosed connection leak are preventing new threads from acquiring connections.",
                    91,
                    service + ", PostgreSQL Primary, HikariCP Pool, API Gateway",
                    String.join("\n",
                            "Run pg_stat_activity to identify and terminate blocking/idle-in-transaction queries",
                            "Temporarily increase maximumPoolSize only if DB CPU/memory headroom permits",
                            "Check recent releases for N+1 queries or missing @Transactional boundaries",
                            "Enable leakDetectionThreshold=2000ms to pinpoint offending stack traces"),
                    "[" + (isProd ? "SEV-1" : "SEV-3") + "] Investigating elevated latency/timeouts on " + service + " (" + env + "). Initial triage indicates database connection pool exhaustion. Next update in 15 mins.",
                    "smart-fallback"
            );
        }

        if (lower.contains("502") || lower.contains("504") || lower.contains("bad gateway") || lower.contains("upstream")) {
            return new TriageResult(
                    isProd ? "SEV-1" : "SEV-2",
                    "Upstream microservice pods are unreachable or timing out behind the ingress/load balancer, typically caused by crash loops, OOM kills, or saturated thread pools.",
                    88,
                    "API Gateway / Ingress, " + service + ", Load Balancer",
                    String.join("\n",
                            "Check pod/container restart counts and readiness probe failures",
                            "Compare traffic spike vs. recent deployment rollout timestamps",
                            "Roll back the latest release if error rate climbed right after deploy",
                            "Scale out healthy replicas and verify upstream timeout thresholds"),
                    "[" + (isProd ? "SEV-1" : "SEV-2") + "] Customers may see 502/504 errors on " + service + " (" + env + "). Engineering is verifying upstream pod health and preparing rollback if needed.",
                    "smart-fallback"
            );
        }

        if (lower.contains("outofmemory") || lower.contains("oom") || lower.contains("heap space")) {
            return new TriageResult(
                    isProd ? "SEV-1" : "SEV-2",
                    "JVM heap memory exhaustion triggered an OutOfMemoryError, likely from unbounded in-memory caching, oversized payload deserialization, or a memory leak under sustained traffic.",
                    93,
                    service + ", JVM Runtime, Container Memory Limit",
                    String.join("\n",
                            "Capture heap dump before restarting affected instances for offline MAT analysis",
                            "Perform rolling restart to restore immediate availability",
                            "Inspect recent changes involving List/Map caching or large JSON responses",
                            "Add bounded pagination/eviction policies and tune -XX:MaxRAMPercentage"),
                    "[" + (isProd ? "SEV-1" : "SEV-2") + "] " + service + " (" + env + ") is experiencing memory pressure/restarts. Rolling recovery is underway while we isolate the allocation spike.",
                    "smart-fallback"
            );
        }

        if (lower.contains("kafka") || lower.contains("consumer lag") || lower.contains("rebalance")) {
            return new TriageResult(
                    isProd ? "SEV-2" : "SEV-3",
                    "Event consumer processing rate fell behind producer throughput, causing consumer lag and/or group rebalance storms due to slow downstream writes or poll timeouts.",
                    85,
                    "Kafka Broker, " + service + " Consumer Group, Downstream Store",
                    String.join("\n",
                            "Verify partition distribution and whether a single hot partition is lagging",
                            "Inspect dead-letter queue (DLQ) for poison-pill messages causing retry loops",
                            "Increase consumer concurrency up to topic partition count",
                            "Check max.poll.interval.ms and downstream batch insert latency"),
                    "[" + (isProd ? "SEV-2" : "SEV-3") + "] Async processing delays observed on " + service + " (" + env + ") due to elevated Kafka consumer lag. Working to drain backlog.",
                    "smart-fallback"
            );
        }

        if (lower.contains("jwt") || lower.contains("401") || lower.contains("unauthorized") || lower.contains("clock skew")) {
            return new TriageResult(
                    isProd ? "SEV-2" : "SEV-3",
                    "Authentication token validation failures are rejecting legitimate requests, commonly caused by rotated signing keys not yet propagated, expired secrets, or NTP clock skew.",
                    84,
                    "Auth Service, " + service + ", API Gateway",
                    String.join("\n",
                            "Verify JWKS/public key cache refresh and active signing key ID (kid)",
                            "Confirm NTP time sync across auth and downstream nodes",
                            "Check recent config/secret rotation commits in CI/CD",
                            "Temporarily dual-trust previous signing key during graceful rollover"),
                    "[" + (isProd ? "SEV-2" : "SEV-3") + "] Elevated 401/auth failures detected on " + service + " (" + env + "). Validating JWT signing key sync and clock drift.",
                    "smart-fallback"
            );
        }

        return new TriageResult(
                isProd ? "SEV-2" : "SEV-3",
                "Unexpected runtime anomaly detected in " + service + ". Log signature indicates unhandled error handling or downstream dependency degradation requiring trace correlation.",
                72,
                service + ", Downstream Dependencies",
                String.join("\n",
                        "Correlate correlation/trace IDs across service logs around incident start",
                        "Check recent deployment diffs and feature flag toggles",
                        "Monitor p95 latency, CPU, and error rate dashboards for blast radius",
                        "Escalate to owning service team if impact continues past 15 minutes"),
                "[" + (isProd ? "SEV-2" : "SEV-3") + "] Investigating an anomaly on " + service + " (" + env + "). Engineering is actively triaging logs and assessing customer impact.",
                "smart-fallback"
        );
    }

    private String buildFallbackPostmortem(Incident inc) {
        String ts = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
                .withZone(ZoneOffset.UTC)
                .format(inc.getCreatedAt());

        StringBuilder actions = new StringBuilder();
        if (inc.getMitigationSteps() != null) {
            for (String line : inc.getMitigationSteps().split("\n")) {
                if (!line.isBlank()) actions.append("- [ ] ").append(line.trim()).append("\n");
            }
        }

        return """
                # Blameless Postmortem: INC-%d — %s

                | Field | Value |
                | :--- | :--- |
                | **Service** | %s |
                | **Environment** | %s |
                | **Severity** | %s |
                | **Status** | %s |
                | **Reported At** | %s |
                | **AI Confidence** | %d%% (%s) |

                ## Executive Summary
                On %s, `%s` in **%s** experienced an incident classified as **%s**. The team triaged the alert, isolated the likely failure path, and executed mitigation steps to protect customer reliability.

                ## Impact
                - **Affected Components:** %s
                - **Customer Symptoms:** Degraded responses or errors tied to `%s`.

                ## Root Cause Analysis
                %s

                ## Remediation & Follow-Up Action Items
                %s- [ ] Add automated alert rule covering this exact log signature
                - [ ] Document runbook shortcut for on-call responders

                ## Lessons Learned
                - Automated triage shortened initial diagnosis and stakeholder communication time.
                - Ensure resilience safeguards (timeouts, retries with backoff, and capacity alerts) are tested in staging before production rollouts.
                """.formatted(
                inc.getId(), inc.getTitle(), inc.getService(), inc.getEnvironment(),
                inc.getSeverity(), inc.getStatus(), ts,
                inc.getConfidence() != null ? inc.getConfidence() : 0,
                inc.getAiProvider(), ts, inc.getService(), inc.getEnvironment(),
                inc.getSeverity(), inc.getAffectedComponents(), inc.getService(),
                inc.getRootCause(), actions.toString()
        );
    }
}
