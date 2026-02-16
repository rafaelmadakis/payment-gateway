# Payment Gateway Microservice

A payment gateway application built with **Java 21**, **Spring Boot 3.4**, **Apache Kafka**, and observability tools (**Prometheus** + **Grafana**).

## Architecture

```
                    ┌─────────────────────────────────────────────┐
                    │            Payment Gateway Core             │
                    │                                             │
  REST API ────────>│  Controller -> Service -> Provider Router   │
                    │       │            │            │            │
                    │       │     Idempotency    ┌───┴───┐        │
                    │       │       Check        │       │        │
                    │       v                Provider Provider    │
                    │   Persistence              A       B        │
                    │   (PostgreSQL)                               │
                    │       │                                      │
                    │       └──── Kafka Event Publishing ──────>  │
                    └─────────────────────────────────────────────┘
                              │                        │
                              v                        v
                         PostgreSQL              Apache Kafka
                                                       │
                              ┌─────────────────────────┘
                              v
                    ┌──────────────────┐
                    │  Event Consumer  │
                    │  (Notifications, │
                    │   Analytics...)  │
                    └──────────────────┘

                    Observability: Prometheus + Grafana
```

## Features

- **Public REST API**: Create payments, query by ID/customer, refund, provider callbacks
- **Domain Rules**: Payment validation, status transitions, amount limits per provider
- **Provider Routing**: Automatic routing based on payment method (Card -> Provider A, PIX/Boleto -> Provider B)
- **Persistence**: PostgreSQL with Flyway migrations
- **Idempotency**: Duplicate request protection via `Idempotency-Key` header
- **Event Publishing**: Kafka events for every payment status change
- **Observability**: Prometheus metrics + pre-configured Grafana dashboard

## Tech Stack

| Component       | Technology                    |
|----------------|-------------------------------|
| Language        | Java 21                       |
| Framework       | Spring Boot 3.4               |
| Database        | PostgreSQL 16                 |
| Migrations      | Flyway                        |
| Messaging       | Apache Kafka (KRaft mode)     |
| Metrics         | Micrometer + Prometheus       |
| Dashboards      | Grafana                       |
| Containerization| Docker + Docker Compose       |

## Getting Started

### Prerequisites

- Docker and Docker Compose
- Java 21 (for local development)
- Maven 3.9+

### Running with Docker Compose

```bash
docker compose up --build
```

This starts all services:

| Service          | URL                          |
|-----------------|------------------------------|
| Payment API      | http://localhost:8080         |
| Prometheus       | http://localhost:9090         |
| Grafana          | http://localhost:3000         |
| Kafka            | localhost:29092 (external)    |
| PostgreSQL       | localhost:5432                |

Grafana credentials: `admin` / `admin`

### Local Development

Start infrastructure only:

```bash
docker compose up postgres kafka prometheus grafana
```

Then run the application:

```bash
./mvnw spring-boot:run
```

## API Reference

### Create Payment

```bash
curl -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: unique-key-123" \
  -d '{
    "amount": 150.00,
    "currency": "BRL",
    "paymentMethod": "CREDIT_CARD",
    "customerId": "customer-001",
    "customerEmail": "customer@example.com",
    "description": "Order #12345",
    "cardLastFour": "4242"
  }'
```

### Get Payment

```bash
curl http://localhost:8080/api/v1/payments/{paymentId}
```

### Get Payments by Customer

```bash
curl http://localhost:8080/api/v1/payments?customerId=customer-001
```

### Refund Payment

```bash
curl -X POST http://localhost:8080/api/v1/payments/{paymentId}/refund
```

### Provider Callback

```bash
curl -X POST http://localhost:8080/api/v1/payments/callback \
  -H "Content-Type: application/json" \
  -d '{
    "paymentId": "uuid-here",
    "providerTransactionId": "PVA-ABC123",
    "status": "APPROVED"
  }'
```

### Health Check

```bash
curl http://localhost:8080/api/v1/health
```

### Prometheus Metrics

```bash
curl http://localhost:8080/actuator/prometheus
```

## Payment Methods & Provider Routing

| Payment Method | Provider   |
|---------------|------------|
| CREDIT_CARD    | Provider A |
| DEBIT_CARD     | Provider A |
| PIX            | Provider B |
| BANK_SLIP      | Provider B |

## Payment Status Flow

```
PENDING -> PROCESSING -> APPROVED -> REFUNDED
                      -> DECLINED
                      -> FAILED
              CANCELLED
```

## Kafka Topics

| Topic            | Description                              |
|-----------------|------------------------------------------|
| payment.events   | All payment lifecycle events             |

## Grafana Dashboard

The pre-provisioned dashboard includes:

- Payments Created / Approved / Declined / Failed counters
- Payment rate per second (time series)
- Payment processing duration (avg/max)
- HTTP request rate by endpoint
- JVM memory usage

## Project Structure

```
payment-gateway/
├── src/main/java/com/paymentgateway/
│   ├── config/          # Kafka configuration
│   ├── controller/      # REST controllers
│   ├── domain/
│   │   ├── entity/      # JPA entities
│   │   ├── enums/       # Status, Method, Currency enums
│   │   └── event/       # Kafka event records
│   ├── dto/
│   │   ├── request/     # API request DTOs
│   │   └── response/    # API response DTOs
│   ├── exception/       # Custom exceptions + global handler
│   ├── kafka/           # Kafka producer + consumer
│   ├── repository/      # JPA repositories
│   └── service/
│       ├── impl/        # Service implementations
│       └── provider/    # Payment provider adapters
├── src/main/resources/
│   ├── db/migration/    # Flyway SQL migrations
│   └── application.yml
├── infra/
│   ├── grafana/         # Grafana dashboards + provisioning
│   └── prometheus/      # Prometheus configuration
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```
