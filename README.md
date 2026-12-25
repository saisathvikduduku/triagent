# Triagent - AI incident copilot

![CI](https://github.com/saisathvikduduku/triagent/actions/workflows/ci.yml/badge.svg)

Triagent answers on-call questions from your team's runbooks. Describe an incident
("checkout is timing out") and it returns step-by-step fixes with exact commands,
citing the runbook it used.

**Phase 1 (this version):** RAG chat over runbooks, running 100% free on your laptop.

## Architecture (phase 1)

```
React (Vite) ──SSE──> Spring Boot API ──> Spring AI ChatClient
                                             │
                          QuestionAnswerAdvisor (RAG)
                                             │
                  PostgreSQL + pgvector  <── embeddings (Ollama nomic-embed-text)
                                             │
                                  LLM (Ollama llama3.1)
```

| Layer     | Tech |
|-----------|------|
| Backend   | Java 21, Spring Boot 3.5, Spring AI 1.0 |
| AI        | Ollama (llama3.1, nomic-embed-text), RAG via QuestionAnswerAdvisor |
| Data      | PostgreSQL 16 + pgvector (HNSW, cosine) |
| Ingestion | Apache Tika (PDF, DOCX, MD, TXT), token-based chunking |
| Frontend  | React 19, TypeScript, Vite, Server-Sent Events streaming |
| DevOps    | Docker Compose, GitHub Actions CI |

## Run it locally

Prerequisites: Java 21, Maven, Node 22, Docker Desktop.

```bash
# 1. Start Postgres (pgvector) and Ollama
docker compose up -d

# 2. Start the backend (first run downloads the models, ~5 GB, takes a few minutes)
cd backend
mvn spring-boot:run

# 3. Start the UI (new terminal)
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 and try a suggested question.

The three sample runbooks in `backend/src/main/resources/runbooks` load automatically
on first start. Add your own with the **Add runbook** button or:

```bash
curl -F "file=@my-runbook.pdf" http://localhost:8080/api/ingest
```

## API

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/chat` | `{"question": "..."}` → full answer |
| GET  | `/api/chat/stream?question=...` | streamed answer (SSE) |
| POST | `/api/ingest` | multipart `file` → adds a runbook |
| GET  | `/actuator/health` | health check |

## Roadmap

- **Phase 2:** MCP tool server (check pod health, query metrics, create ticket) + agent that takes actions
- **Phase 3:** Kafka event-driven services, Spring Security + Keycloak, Resilience4j around LLM calls
- **Phase 4:** Neo4j service-dependency graph for root-cause analysis (GraphRAG)
- **Phase 5:** Kubernetes + Helm, Terraform to AWS, Amazon Bedrock models, OpenTelemetry + Grafana
