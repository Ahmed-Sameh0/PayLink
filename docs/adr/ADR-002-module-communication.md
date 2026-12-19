# ADR-002: Communicate Through Ports and Domain Events; Define the Runtime Event Boundary

- **Status:** Accepted for in-process module communication; external broker/service-split requirement remains to be verified.
- **Date:** 2026-12-18
- **Decision owners:** PayLink team

## Context

Payment processing needs wallet operations, biller communication, fraud checks and notification/reconciliation capabilities. Direct access to another module's repositories or persistence entities would couple business logic to implementation details. Notifications should not delay the payment response. Reconciliation needs read access to payment outcomes and a controlled way to resolve unknown payments.

The supplied report describes `PaymentEventObserver`, `PaymentLookupPort`, and `UnknownPaymentResolverPort`. The prompt log also records a team decision not to introduce an unagreed external broker late in Phase 2.

## Options considered

| Option | Advantages | Disadvantages |
|---|---|---|
| Direct calls between concrete services/repositories | Easy to implement initially | Tight coupling; persistence leaks across modules; harder to test or extract |
| In-process ports and Spring application events | Low operational complexity; clear contracts; suitable for a modular monolith | Events are not durable by default; all consumers share process lifecycle |
| External broker (e.g. RabbitMQ/Kafka) | Durable queues, retries, consumer isolation, independent services | Additional deployment/configuration/monitoring; message duplication and delivery semantics must be handled |
| Separate notification/reconciliation services with HTTP APIs | Independent deployment without a broker | Synchronous availability dependency and more network failure handling |

## Decision

Use module-owned ports for request/response interactions. Use an event/observer contract for payment lifecycle notifications. Keep payment orchestration independent of notification implementation. For reconciliation, use narrow read/resolve ports rather than reaching into payment persistence.

The current documented team decision is to use in-process Spring events rather than add an external broker that the team had not agreed to use. **This decision alone does not prove the Phase 2 event-driven evolution criterion is satisfied.** The brief explicitly asks for Notifications and Reconciliation to evolve through a message broker/event bus or an equivalent service split running in Docker Compose. The final repository and Compose deployment must demonstrate that boundary. If the final implementation remains in-process only, record this ADR as a known gap rather than claiming compliance.

## Consequences

- Producers publish business events/contracts, not notification-specific commands.
- Consumers must be idempotent because event delivery may be repeated in a broker-backed design.
- If a broker is introduced, define event schema/versioning, retry policy, dead-letter handling, correlation IDs and persistence/outbox strategy.
- Unknown payments must remain held until biller outcome is established; event delivery failure must not trigger an unsafe refund.

## Evidence to attach

- Actual event publisher and listener source paths.
- `docker-compose.yml` showing the broker or separately deployed service(s), if implemented.
- Integration test showing event publication and consumption.
- If no broker/service split exists, mark the relevant criterion incomplete in the final report.
