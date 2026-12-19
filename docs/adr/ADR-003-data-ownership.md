# ADR-003: SQL Server with Flyway Migrations and Module-Owned Data

- **Status:** Accepted as the repository's documented database choice; verify migration execution on a clean database.
- **Date:** 2026-12-18
- **Decision owners:** PayLink team

## Context

PayLink stores financial records: wallets, ledger entries, funds holds, payments, histories, refunds, callback identifiers, biller catalog data and fee rules. Financial amounts require exact decimal storage. Schema changes must be repeatable from a clean clone and must not be applied through implicit ORM schema generation.

## Options considered

| Option | Advantages | Disadvantages |
|---|---|---|
| Microsoft SQL Server + Flyway | Relational constraints and transactions; aligns with project environment; versioned migrations | Requires a database container/runtime; SQL dialect-specific migrations |
| PostgreSQL + Flyway | Strong relational support; broad ecosystem; portable container setup | Would change the team's selected DB and may require adapting SQL/configuration |
| ORM auto-DDL without migrations | Fast initial setup | Poor auditability and reproducibility; risky for a financial schema |

## Decision

Use Microsoft SQL Server as the relational database and Flyway as the schema migration authority. Disable Hibernate schema mutation (`ddl-auto: none`, where configured). Use fixed-precision decimal columns for money and enforce uniqueness for idempotency keys and callback event IDs at the database level.

Each module should own its tables and expose application ports for cross-module access. A shared database does not mean modules should directly manipulate each other's persistence entities.

## Data ownership proposal

| Module | Data it owns |
|---|---|
| `accounts` | Users, account blocks, wallets, ledger entries, funds holds, wallet top-ups |
| `payment` | Payments, payment histories, refund requests, processed callback/idempotency records where implemented |
| `catalog` | Billers, biller services, required input fields |
| `fees` | Fee rules and promotions |
| `notification` | Notification templates, delivery attempts/status where persisted |
| `reconciliation` | Settlement batches, parsed records, discrepancy reports where persisted |
| `shared` | Cross-cutting value objects/contracts; avoid making it a dumping ground |

Ownership must be checked against the actual Flyway scripts before submission; this table is the intended logical ownership, not a claim that every module currently has dedicated tables.

## Consequences

- Migrations are reviewed and applied in version order.
- Never edit an already-applied migration in a shared environment; add a new migration.
- Test migrations against an empty SQL Server database in CI or a clean Compose deployment.
- Use database constraints and transactions for money invariants, not only Java-level checks.

## Evidence to attach

- `src/main/resources/db/migration/` migration files.
- Clean-database migration log and resulting table count.
- Tests for idempotency uniqueness and concurrent wallet operations.
