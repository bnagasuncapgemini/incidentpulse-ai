package com.incidentpulse.service;

import com.incidentpulse.dto.CreateIncidentRequest;
import com.incidentpulse.repository.IncidentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final IncidentRepository repository;
    private final IncidentService incidentService;

    public DataSeeder(IncidentRepository repository, IncidentService incidentService) {
        this.repository = repository;
        this.incidentService = incidentService;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;

        incidentService.createIncident(new CreateIncidentRequest(
                "Checkout API HikariCP Pool Exhausted",
                "checkout-service",
                "Production",
                "2026-12-20T16:12:04Z ERROR [http-nio-8080-exec-41] HikariPool-1 - Connection is not available, request timed out after 30000ms (total=20, active=20, idle=0, waiting=84)"
        ));

        incidentService.createIncident(new CreateIncidentRequest(
                "Payment Gateway 502 Bad Gateway Spike",
                "payment-gateway",
                "Production",
                "2026-12-20T14:40:19Z ERROR nginx ingress: upstream prematurely closed connection while reading response header from upstream payment-gateway:8080, status=502"
        ));

        var resolved = incidentService.createIncident(new CreateIncidentRequest(
                "Order Events Kafka Consumer Lag",
                "notification-worker",
                "Staging",
                "2026-12-20T09:15:52Z WARN KafkaConsumerGroup orders-notify-v2 consumer lag=42810 exceeded threshold, frequent group rebalance detected"
        ));
        incidentService.updateStatus(resolved.getId(), "RESOLVED");
    }
}
