# PayLink Phase 2 — Documentation Index

This folder contains the Phase 2 written deliverables prepared from the supplied repository snapshot and the Student Brief.

## Deliverables in this pack

| Location | Purpose | Brief requirement |
|---|---|---|
| `adr/ADR-001-architecture-style.md` | Architecture style decision and alternatives | At least 3 ADRs |
| `adr/ADR-002-module-communication.md` | Module communication and event evolution | At least 3 ADRs; event-driven evolution |
| `adr/ADR-003-data-ownership.md` | Data ownership and SQL Server decision | At least 3 ADRs |
| `quality/architecture-quality-analysis.md` | Performance, availability, modifiability | One-page quality analysis |
| `patterns/design-patterns-catalogue.md` | Five patterns, problem, AI refactoring critique, code locations | Five design patterns |
| `testing/hard-case-test-matrix.md` | Traceability for the eight required hard cases | One automated test per hard case |
| `deployment/deployment-comparison.md` | Local deployment vs two cloud options | One-page deployment comparison |
| `change-requests/electroco-v2-change-record.md` | ElectroCo v2 scope and change-isolation evidence checklist | Change request; exact changed files |

## Explicitly not included

At the user's request, this pack does **not** include:
- OpenAPI specification (`openapi.yaml`)
- Prompt log (`docs/prompt-log.md`)
- Final report (PDF/Markdown)

Those are separate deliverables and should remain separate.

## Important evidence rule

These documents describe the design and provide evidence checklists. They do not claim that tests passed, coverage exceeded 70%, deployment/rollback succeeded, or the broker/service split is running unless a CI run, deployment log, or source evidence proves it. Fill in only measured results from the final tagged commit.
