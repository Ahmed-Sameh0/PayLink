# Architecture Quality Analysis

**Chosen architecture:** Layered / Hexagonal Modular Monolith  
**Scope:** Performance, availability/resilience, and modifiability as required by the PayLink Student Brief.

## 1. Performance

A single Spring Boot process avoids inter-service network hops for core payment orchestration. Ports/adapters keep biller HTTP calls explicit, and the payment flow can apply configured timeouts. SQL Server transactions and constraints are appropriate for wallet holds, ledger entries and idempotency.

The main performance risks are external biller latency, database contention on wallet balances/ledger rows, synchronous work on the payment request path, and unbounded retry behaviour. The brief's target load (100 payments/second for one minute, if retained in the NFR section) must be measured; architecture reasoning is not a benchmark.

**Validation required:** run a repeatable load test against the complete Compose stack; report throughput, p95/p99 latency, error rate, CPU/memory, database connection saturation, and biller timeout behaviour. Do not report target performance as achieved without results.

## 2. Availability and Resilience

The modular monolith has a simple deployment topology, but the application is one failure domain. SQL Server and biller availability affect payment operations. A biller timeout must produce an `UNKNOWN` outcome when the system cannot establish whether the biller accepted the payment; funds must remain held until a status query/callback/reconciliation resolves the outcome. Automatic refund of an unknown payment is unsafe.

Resilience controls should include bounded timeouts, controlled retries with backoff, idempotency keys, duplicate callback protection, health checks, and a reconciliation process. Notification failure should not reverse a successful payment. If notifications/reconciliation are moved to a broker or separate services, consumers must be idempotent and retry/dead-letter behaviour must be tested.

**Validation required:** demonstrate database health checks, app health endpoint, biller timeout/unknown path, duplicate callback handling, notification provider failure/retry, and rollback to the previous image/tag.

## 3. Modifiability

The architecture's strongest quality is modifiability. `BillerGatewayPort`/adapter boundaries isolate different protocols (REST/JSON, XML, asynchronous callbacks, and ElectroCo v2 signing/conversion). Fee strategies and fraud rules can be changed without rewriting payment orchestration if the module contracts remain stable. Module-owned ports reduce dependency on another module's JPA implementation.

The principal risk is erosion of boundaries through direct imports, shared mutable entities, or cross-module repository access. Adding a new biller should require a new adapter/configuration and tests, not changes to payment business rules.

**Validation required:** use the ElectroCo v2 change as a change-isolation example and attach a Git diff proving only integration-related files changed. Add an architecture test/review to prevent forbidden dependencies.

## Quality conclusion

The modular monolith is a reasonable trade-off for a student team: it reduces operational complexity while retaining explicit boundaries. Its performance and resilience claims remain hypotheses until load, failure, health-check and rollback evidence is attached. The current in-process event approach is not durable by itself and must not be described as a broker-backed service split unless the runtime configuration proves it.
