# IncidentPulse AI

An **AI-powered Incident Triage, Log Analyzer & Blameless Postmortem Generator** built with **React 18 (Vite + Tailwind CSS)**, **Spring Boot 3.4 (Java 21)**, **Spring Data JPA**, and **Gemini AI** (with a built-in smart fallback analyzer so it works out of the box even without an API key).

## Features

- **Instant Log Triage:** Paste raw stack traces, gateway errors, or alerts and get automated **Severity (`SEV-1` to `SEV-4`)**, **Root-Cause Hypothesis**, **Confidence Score**, **Affected Components**, and **Mitigation Checklist**.
- **Real Gemini AI + Deterministic Fallback:** Set `GEMINI_API_KEY` to use `gemini-2.5-flash` via Spring `RestClient`. Without a key, a built-in SRE pattern engine analyzes common failure modes (`502/504`, `HikariCP`, `OOM`, `Kafka lag`, `JWT/401`, `DNS`, etc.).
- **Blameless Postmortem Generator:** One-click generation of a structured Markdown postmortem ready to copy or download.
- **Slack Status Update:** Auto-drafted, copy-ready stakeholder update for every incident.
- **Live Metrics & Filters:** Track open incidents, critical `SEV-1`/`SEV-2` count, resolution rate, and filter by severity, status, or keyword.
- **Strict Validation:** Jakarta Bean Validation on every backend DTO + real-time client validation + unified JSON error handling.

## Project Structure

```
incidentpulse-ai/
├── docker-compose.yml
├── .env.example
├── backend/                     # Spring Boot 3.4 + Java 21 + JPA (H2 dev / PostgreSQL prod)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/incidentpulse/
│       │   ├── IncidentPulseApplication.java
│       │   ├── config/CorsConfig.java
│       │   ├── controller/IncidentController.java
│       │   ├── dto/ (CreateIncidentRequest, UpdateStatusRequest, MetricsResponse)
│       │   ├── exception/GlobalExceptionHandler.java
│       │   ├── model/Incident.java
│       │   ├── repository/IncidentRepository.java
│       │   └── service/ (AiAnalysisService, IncidentService, DataSeeder)
│       └── resources/application.properties
└── frontend/                    # React 18 + Vite + Tailwind CSS + Lucide Icons
    ├── Dockerfile
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── App.jsx
        ├── api.js
        ├── main.jsx
        ├── index.css
        └── components/ (IncidentModal.jsx, IncidentDetail.jsx, MetricCard.jsx)
```

## Quick Start (Local)

### 1. Start the Spring Boot Backend
Requires **Java 21+** and **Maven 3.9+**.

```bash
cd backend
# Optional: enable live Gemini AI
export GEMINI_API_KEY="your-gemini-api-key"   # Windows PowerShell: $env:GEMINI_API_KEY="your-key"
mvn spring-boot:run
```
Backend runs at `http://localhost:8080` (H2 console at `/h2-console`).

### 2. Start the React Frontend
Requires **Node.js 20+**.

```bash
cd frontend
npm install
npm run dev
```
Frontend runs at `http://localhost:5173` and proxies `/api` requests to the backend.

## Quick Start (Docker Compose)

```bash
cp .env.example .env
# Optional: add GEMINI_API_KEY in .env
docker compose up --build
```

## API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Service health & AI mode (`gemini-live` / `smart-fallback`) |
| `GET` | `/api/metrics` | KPI summary counts and severity breakdown |
| `GET` | `/api/incidents` | List incidents (supports `?search=`, `?severity=`, `?status=`) |
| `POST` | `/api/incidents` | Submit incident log & run AI root-cause triage |
| `PATCH` | `/api/incidents/{id}/status` | Update status (`OPEN`, `INVESTIGATING`, `MITIGATED`, `RESOLVED`) |
| `POST` | `/api/incidents/{id}/postmortem` | Generate blameless Markdown postmortem |
| `DELETE` | `/api/incidents/{id}` | Delete an incident record |
