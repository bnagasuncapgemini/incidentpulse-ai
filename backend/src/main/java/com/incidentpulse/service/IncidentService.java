package com.incidentpulse.service;

import com.incidentpulse.dto.CreateIncidentRequest;
import com.incidentpulse.dto.MetricsResponse;
import com.incidentpulse.model.Incident;
import com.incidentpulse.repository.IncidentRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class IncidentService {

    private final IncidentRepository repository;
    private final AiAnalysisService aiService;

    public IncidentService(IncidentRepository repository, AiAnalysisService aiService) {
        this.repository = repository;
        this.aiService = aiService;
    }

    public List<Incident> listIncidents(String search, String severity, String status) {
        List<Incident> all = repository.findAllByOrderByCreatedAtDesc();
        return all.stream()
                .filter(i -> severity == null || severity.isBlank() || severity.equalsIgnoreCase("ALL") || i.getSeverity().equalsIgnoreCase(severity))
                .filter(i -> status == null || status.isBlank() || status.equalsIgnoreCase("ALL") || i.getStatus().equalsIgnoreCase(status))
                .filter(i -> {
                    if (search == null || search.isBlank()) return true;
                    String q = search.toLowerCase();
                    return i.getTitle().toLowerCase().contains(q)
                            || i.getService().toLowerCase().contains(q)
                            || (i.getRootCause() != null && i.getRootCause().toLowerCase().contains(q));
                })
                .toList();
    }

    public Incident createIncident(CreateIncidentRequest req) {
        AiAnalysisService.TriageResult result = aiService.analyzeIncident(
                req.title().trim(),
                req.service().trim(),
                req.environment().trim(),
                req.rawLog().trim()
        );

        Incident inc = new Incident();
        inc.setTitle(req.title().trim());
        inc.setService(req.service().trim());
        inc.setEnvironment(req.environment().trim());
        inc.setRawLog(req.rawLog().trim());
        inc.setSeverity(result.severity());
        inc.setStatus("OPEN");
        inc.setRootCause(result.rootCause());
        inc.setConfidence(result.confidence());
        inc.setAffectedComponents(result.affectedComponents());
        inc.setMitigationSteps(result.mitigationSteps());
        inc.setSlackUpdate(result.slackUpdate());
        inc.setAiProvider(result.aiProvider());
        return repository.save(inc);
    }

    public Incident updateStatus(Long id, String status) {
        Incident inc = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Incident INC-" + id + " not found"));
        inc.setStatus(status);
        return repository.save(inc);
    }

    public Incident generatePostmortem(Long id) {
        Incident inc = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Incident INC-" + id + " not found"));
        String md = aiService.generatePostmortem(inc);
        inc.setPostmortemMarkdown(md);
        return repository.save(inc);
    }

    public void deleteIncident(Long id) {
        if (!repository.existsById(id)) {
            throw new NoSuchElementException("Incident INC-" + id + " not found");
        }
        repository.deleteById(id);
    }

    public MetricsResponse getMetrics() {
        List<Incident> all = repository.findAll();
        long open = all.stream().filter(i -> !"RESOLVED".equals(i.getStatus())).count();
        long criticalOpen = all.stream()
                .filter(i -> !"RESOLVED".equals(i.getStatus()))
                .filter(i -> "SEV-1".equals(i.getSeverity()) || "SEV-2".equals(i.getSeverity()))
                .count();
        long resolved = all.stream().filter(i -> "RESOLVED".equals(i.getStatus())).count();
        long gemini = all.stream().filter(i -> "gemini-live".equals(i.getAiProvider())).count();

        Map<String, Long> sevMap = new LinkedHashMap<>();
        sevMap.put("SEV-1", 0L);
        sevMap.put("SEV-2", 0L);
        sevMap.put("SEV-3", 0L);
        sevMap.put("SEV-4", 0L);
        for (Incident i : all) {
            sevMap.merge(i.getSeverity(), 1L, Long::sum);
        }

        return new MetricsResponse(all.size(), open, criticalOpen, resolved, gemini, sevMap);
    }
}
