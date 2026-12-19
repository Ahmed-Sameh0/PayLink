# ADR-001: Adopt a Layered / Hexagonal Modular Monolith

- **Status:** Accepted as the architecture described by the Phase 2 repository/report; verify against the final merged source.
- **Date:** 2026-12-18
- **Decision owners:** PayLink team

## Context

PayLink is a wallet and bill-payment backend. It must protect money movement, integrate with billers that use different protocols, and remain understandable and deployable by a student team. The source is organized into business modules such as `accounts`, `payment`, `catalog`, `fees`, `integration`, `fraud`, `notification`, `reconciliation`, and `shared`.

The system needs clear boundaries without the operational cost of deploying many independent services.

## Options considered

| Option | Advantages | Disadvantages |
|---|---|---|
| Layered / hexagonal modular monolith | One deployable application; simple local Docker deployment; ports isolate external systems; module boundaries can be tested | Requires discipline to prevent cross-module coupling; shared process means one deployment unit |
| Microservices from the beginning | Independent deployment and scaling; stronger runtime isolation | More infrastructure, network failure modes, distributed transactions, service discovery and operational overhead |
| Traditional layered monolith without explicit ports | Simple structure and low setup cost | External biller protocols and persistence concerns can leak into business logic; harder to replace adapters |

## Decision

Use a **Layered / Hexagonal Modular Monolith**. Each business module owns its domain and application use cases and exposes narrow contracts (ports). Infrastructure adapters implement those contracts. REST controllers form the presentation boundary. Cross-module interactions should use application-level contracts rather than directly importing another module's JPA entities or repositories.

## Consequences

**Positive**
- Biller-specific REST/XML/signing details can remain in `integration`.
- Payment orchestration can depend on `BillerGatewayPort` and `WalletPort`, not concrete infrastructure.
- A single application and SQL Server instance are practical for local development and demonstration.
- Modules can be extracted later if there is a demonstrated scaling or ownership need.

**Trade-offs / risks**
- Package boundaries are conventions unless enforced by tests or architecture rules.
- A defect in one module can still affect the whole application process.
- In-process calls/events are not durable across process failure unless persisted or backed by a broker.

## Evidence to attach

- Repository package tree at the final tag.
- `docs/design/architecture.puml` and `docs/design/domain-class-diagram.puml`.
- CI result for the final commit.
- Any architecture test or code review evidence enforcing module boundaries.
