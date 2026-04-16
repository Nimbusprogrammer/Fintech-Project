# Finance Transaction Ledger and Fraud-Flagging Service

This repository implements a compact fintech-flavoured backend system in Java 17 using Spring Boot, Kafka, PostgreSQL, Flyway, Docker, and Prometheus. It ingests transaction events through a producer API, processes them asynchronously through Kafka, persists them in PostgreSQL, and flags suspicious activity through a small Strategy-pattern rule engine.

## Architecture

```mermaid
flowchart LR
    Client["Client"] -->|POST /transactions| Producer["Producer Service"]
    Producer -->|transactions.ingested| Kafka["Kafka"]
    Kafka -->|Consume| Consumer["Consumer Service"]
    Consumer -->|Persist ledger + flags| Postgres["PostgreSQL"]
    Consumer -->|transactions.flagged| Flagged["Flagged Topic"]
    Prometheus["Prometheus"] -.->|Scrape /actuator/prometheus| Producer
    Prometheus -.->|Scrape /actuator/prometheus| Consumer
```

## What The Project Demonstrates

- Event-driven backend flow with Spring Boot producer and consumer services.
- Kafka-based asynchronous ingestion with user-keyed partitioning.
- PostgreSQL persistence with Flyway migrations and duplicate protection through `UNIQUE (user_id, idempotency_key)`.
- Fraud screening with two rules:
  - Velocity rule: flags when a user already has 5 transactions in the trailing 60 seconds.
  - Amount anomaly rule: flags when the current amount exceeds the user's rolling `mean + 3 sigma` threshold across the latest approved transactions.
- Query APIs for paginated ledger retrieval and flagged-history lookup.
- API-key protection on producer and consumer HTTP endpoints.
- Prometheus-ready metrics via Spring Boot Actuator.
- JUnit 5 and Mockito unit tests for the fraud rules, rule engine, Kafka consumer flow, and producer controller validation/security.

## Modules

- `shared-api`: shared Kafka event contracts.
- `producer-service`: receives `POST /transactions`, validates requests, and publishes to Kafka.
- `consumer-service`: consumes transactions, applies fraud rules, persists records, publishes flagged events, and exposes query APIs.

## Quick Start

1. Make sure Docker Desktop is running.
2. From the project root:

```bash
docker-compose up --build
```

3. Services:

- Producer API: `http://localhost:8081`
- Consumer API: `http://localhost:8082`
- Prometheus: `http://localhost:9090`

## Sample Requests

### Ingest a transaction

```bash
curl -X POST http://localhost:8081/transactions \
  -H "Content-Type: application/json" \
  -H "X-API-Key: finance-secret-key" \
  -d '{
        "idempotencyKey": "txn-1001",
        "userId": "user_777",
        "amount": 25000.50,
        "currency": "INR",
        "timestamp": "2026-04-17T10:00:00Z"
      }'
```

### Query transactions for a user

```bash
curl "http://localhost:8082/transactions?userId=user_777&flagged=true&page=0&size=10" \
  -H "X-API-Key: finance-secret-key"
```

### Query flagged history for a user

```bash
curl "http://localhost:8082/users/user_777/flagged?page=0&size=10" \
  -H "X-API-Key: finance-secret-key"
```

## Testing

Run tests from the project root:

```bash
mvn test
```

Current automated coverage focuses on:

- Fraud-rule evaluation logic.
- Rule-engine short-circuit behaviour.
- Kafka consumer duplicate-handling flow.
- Producer controller validation and API-key enforcement.

## RCA: Duplicate Event Consumption During Kafka Rebalance

### Situation

During local load testing, duplicate transaction processing appeared when the consumer group was rebalanced while in-flight messages were still being handled.

### Root Cause

Offsets could be re-delivered before persistence-level deduplication existed, so the same Kafka message could be retried and attempted again.

### Fix

1. Added a PostgreSQL uniqueness constraint on `(user_id, idempotency_key)` as the source of truth.
2. Switched the Kafka listener to manual acknowledgements.
3. Acknowledge only after successful persistence or safe duplicate detection.
4. Evaluate fraud rules before saving the current transaction so historical checks are computed against prior data instead of including the in-flight event itself.

This gives effectively-once behaviour at the persistence boundary for duplicate delivery scenarios, which is the most important guarantee for this project.
