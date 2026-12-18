# PayLink

**Bill-payment and digital wallet backend** — a Java 21 / Spring Boot modular monolith for customers, agents, support staff, and administrators.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.0-brightgreen)
![SQL Server](https://img.shields.io/badge/SQL%20Server-2022-blue)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)

PayLink lets users top up a wallet and pay utility bills (electricity, water, mobile top-up) through external billers that speak different protocols. The core design goal is that **money is never lost or double-charged**, and that **adding or changing a biller never touches the payment logic**.

---

## Features

- **Accounts & wallets** — customers and agents, verification levels (BASIC / VERIFIED), append-only ledger, funds holds, card and cash top-ups
- **Bill payment lifecycle** — catalog validation, fee calculation, fraud checks, wallet hold, biller submission, capture or release
- **Idempotent payments** — replaying the same `idempotencyKey` returns the existing payment; a different payload is rejected
- **Multiple biller protocols** — REST/JSON, SOAP-style XML, signed v2 JSON, and asynchronous webhook callbacks
- **Fee engine** — fixed, percentage-with-minimum, and tiered fees, promotions, agent commission
- **Fraud rule chain** — blocked account, amount limits, daily limit, velocity block
- **Safe handling of unknown outcomes** — a payment in `UNKNOWN` is never refunded automatically; funds stay held until requery, callback, or reconciliation resolves it
- **Audit trail** — every money movement and admin action is logged in an append-only audit log

---

## Architecture

PayLink is a **Layered / Hexagonal Modular Monolith**: one Spring Boot process and one SQL Server instance, with strict module boundaries enforced in code.

Each module has five packages, with dependencies pointing inward:

```
presentation  →  application  →  domain
infrastructure →  application  →  domain
config  (Spring wiring only)
```

| Package | Contents |
|---|---|
| `domain` | Pure Java business rules, no framework dependencies |
| `application` | Use cases and ports (interfaces) |
| `infrastructure` | JPA entities, repositories, HTTP clients, adapters |
| `presentation` | REST controllers and DTOs |
| `config` | Explicit Spring `@Configuration` bean wiring |

Modules never import each other's repositories or entities. Cross-module calls go through ports owned by the consuming module and implemented by an adapter in the providing module (for example `WalletPort` in `payment`, implemented by `PaymentWalletAdapter` in `accounts`).

### Why a modular monolith with Ports & Adapters

- **Low operational overhead** — one container and one database, simple to run and debug
- **Modifiability** — biller protocols hide behind `BillerAdapter` and `BillerGatewayPort`
- **Evolution path** — `notification` and `reconciliation` already talk to the rest of the system through narrow ports, so they can later move behind a message broker or become separate services

### Modules

| Module | Responsibility |
|---|---|
| `accounts` | Users, roles, verification levels, wallets, ledger, holds, top-ups |
| `payment` | Payment lifecycle, idempotency, orchestration, refunds, requery |
| `fees` | Fee rules, promotions, agent commission |
| `catalog` | Billers, services, min/max amounts, required input fields |
| `integration` | ElectroCo v1/v2, AquaCo, TopUpNet adapters and callback |
| `fraud` | Rule chain for blocking and limits |
| `notification` | Templates, SMS/email/push dispatcher, retry policy |
| `reconciliation` | Settlement CSV parsing, difference detection, unknown-payment resolution |
| `shared` | `Money`, `VerificationLevel`, `AuditLogPort` |

---

## Payment flow

1. **Validate catalog & price** — confirm the biller/service is active, validate inputs, compute `totalAmount = billAmount + feeAmount`
2. **Create idempotent record** — `InitiatePayment`
3. **Run fraud checks** — rejection stops the flow before any funds are touched
4. **Hold wallet funds** — `FUNDS_HELD` on success, `REJECTED` if balance is insufficient
5. **Send to biller** — `SENT_TO_BILLER` is persisted first, then the biller is called:
   - `CONFIRMED` → capture funds, `COMPLETED`
   - `REFUSED` → `FAILED`, release funds, `REFUNDED`
   - `UNKNOWN` → funds stay held until requery / reconciliation
   - `ACCEPTED` → wait for the asynchronous callback

---

## Design patterns

| Pattern | Where |
|---|---|
| Adapter | `integration` — one adapter per biller protocol behind `BillerGatewayPort` |
| Factory | `BillerAdapterFactory`, `FeeStrategyFactory` |
| Strategy | `fees` — `FixedFee`, `PercentageFee`, `TieredFee` |
| Chain of Responsibility | `fraud` — `FraudRule` chain |
| Observer | `notification` — `PaymentEventObserver`, `NotificationDispatcher` |
| State machine (enum-based) | `payment` — `Payment`, `PaymentStatus`, `PaymentHistory` |

---

## Tech stack

- Java 21, Spring Boot 3.5.0
- SQL Server 2022, Spring Data JPA, Flyway migrations
- Springdoc OpenAPI (`springdoc-openapi-starter-webmvc-ui` 2.8.8), Spring Boot Actuator
- JUnit tests, JaCoCo coverage, Checkstyle (Google checks)
- Docker Compose, GitHub Actions

---

## Getting started

### Prerequisites

- Docker and Docker Compose
- (Optional, for running outside Docker) JDK 21 and Maven

### Run everything

```bash
docker compose --profile billers up --build
```

| Service | Port | Description |
|---|---|---|
| `db` | 1433 | SQL Server 2022 with a persistent volume |
| `db-init` | — | One-shot container that creates the `paylink` database |
| `app` | 8080 | PayLink backend (Flyway migrations run on startup) |
| `mock-billers` | 9001–9003 | Mock external billers (enabled by `--profile billers`) |

The mock billers are intentionally decoupled from the app, so a biller outage never prevents the backend from starting. To run without them, omit `--profile billers`.

### Useful URLs

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health check: `http://localhost:8080/actuator/health`

### Run the tests

```bash
mvn -B test
```

JaCoCo's report is generated at `target/site/jacoco/index.html`.

---

## Mock billers

Standalone Dockerized Java servers in `mock-billers/`, kept outside `src/`:

| Mock | Port | Behavior |
|---|---|---|
| ElectroCoMock | 9001 | REST/JSON electricity biller with configurable failures and delays |
| AquaCoMock | 9002 | SOAP-style XML water biller, exact-amount enforcement, distinct error codes |
| TopUpNetMock | 9003 | Async mobile top-up: replies *accepted*, then POSTs the final status to `/api/callbacks/topupnet` |

---

## REST API

Full, interactive documentation is available in Swagger UI. Summary:

| Area | Endpoints |
|---|---|
| Accounts | `POST /api/accounts/customers`, `/agents`, `/login`; `GET /api/accounts/{id}`; `POST /api/accounts/{id}/verify`, `/block`, `/unblock` |
| Wallets | `GET /api/wallets/{ownerId}`, `/history`; `POST /api/wallets/{ownerId}/topups/card`, `/topups/cash` |
| Payments | `POST /api/payments`, `/api/payments/inquiry`, `/api/payments/{reference}/requery`; `GET /api/payments/{reference}` |
| Refunds | `POST /api/refunds/{refundRequestId}/approve` |
| Callbacks | `POST /api/callbacks/topupnet` |

---

## Database

Schema changes are owned strictly by Flyway (`spring.jpa.hibernate.ddl-auto: none`). Five migrations define 16 tables:

| Migration | Tables |
|---|---|
| `V1__payments` | `payments`, `payment_histories` |
| `V2__accounts_and_wallets` | `users`, `account_blocks`, `wallets`, `ledger_entries`, `funds_holds`, `wallet_top_ups` |
| `V3__audit_logs` | `audit_logs` |
| `V4__payment_integration_updates` | `refund_requests`, `processed_callbacks` (+ columns on `payments`) |
| `V5__catalog_and_fee_rules` | `billers`, `biller_services`, `required_input_fields`, `fee_rules`, `promotions` (+ seed data) |

Money columns use `DECIMAL(19,4)` with an explicit currency. A unique constraint on `payments.idempotency_key` and a primary key on `processed_callbacks.event_id` prevent duplicate payments and duplicate webhooks at the database level.

---

## Configuration: ElectroCo API version

ElectroCo supports two API versions. v1 is the default; switch to v2 (piaster amounts, signed requests) with:

```properties
paylink.billers.electroco.api-version=v2
paylink.billers.electroco.signing-secret=<your-secret>
```

Only the `integration` module is involved in this switch; no other module changes.

---

## CI/CD

GitHub Actions (`.github/workflows/ci.yml`) runs on every push and pull request to `main`, using JDK 21 (Temurin):

1. Compile — `mvn -B clean compile test-compile`
2. Lint — `mvn -B checkstyle:check`
3. Test & coverage — `mvn -B test` (JaCoCo)
4. Container check — `docker build -t paylink-backend:ci .`

**Rollback (local deployment):** revert to the previous tagged commit/image and run `docker compose up -d`. Never edit already-applied Flyway migrations.

---

## Project structure

```
PayLink/
├── src/
│   ├── main/java/…/
│   │   ├── accounts/   payment/   fees/   catalog/
│   │   ├── integration/   fraud/   notification/   reconciliation/
│   │   ├── shared/
│   │   └── PayLinkApplication.java
│   └── test/java/…
├── mock-billers/          # standalone mock ElectroCo / AquaCo / TopUpNet
├── docs/
│   ├── requirements.md
│   ├── design/            # UML and architecture diagrams
│   └── prompt-log.md      # AI-assisted development log
├── docker-compose.yml
└── .github/workflows/ci.yml
```

---

## Documentation

- Requirements: [`docs/requirements.md`](docs/requirements.md)
- Architecture and class diagrams: [`docs/design/`](docs/design/)
- AI prompt log: [`docs/prompt-log.md`](docs/prompt-log.md)

---

## Team

| Name | Student ID |
|---|---|
| [Insert name] | [Insert ID] |
| [Insert name] | [Insert ID] |
| [Insert name] | [Insert ID] |

Cairo University — Faculty of Computers and Artificial Intelligence (FCAI)
