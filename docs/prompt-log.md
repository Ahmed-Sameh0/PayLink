# PayLink – Prompt Log (Phase 1)

This file records the AI prompts used during the PayLink requirements and design work, together with the main result and the team's evaluation of each answer.

---

## Use Case Diagram

**Date:** 2026-11-24  
**Author:** Ahmed Sameh  
**Stage:** Design (Use Case Diagram)  
**Tool and model:** Claude Sonnet 5.5  
**Purpose:** Making the use case diagram.

**Prompt:**

```text
<role>
You are a senior software analyst using UML.
</role>

<context>
PayLink is a bill-payment and wallet backend in Egypt. Customers pay
electricity, water and mobile bills from a wallet that has an available
balance and a held balance. Agents are shops that pay on behalf of customers
and earn a commission. A payment passes through: login, bill inquiry, fee
calculation, idempotency check, fraud and limit checks, a hold on the funds,
a call to the biller, and a notification. If the biller does not answer in
time, the payment becomes Unknown and is re-queried later. If the biller
refuses, the held funds are released back to the wallet. TopUpNet answers
asynchronously through a callback. Each night the billers send settlement
files and PayLink compares them with its own records.
</context>

<task>
Generate a PlantUML use-case diagram for the whole PayLink system.
</task>

<actors>
Primary actors (left side): Customer, Agent, Admin, Support Employee.
Secondary actors (right side): ElectroCo, AquaCo, TopUpNet (billers),
SMS/Push Provider, Scheduler (a timer that triggers background jobs).
There is no inheritance between actors. Agent is a separate actor.
NetCo is intentionally omitted (optional biller).
</actors>

<use_cases>
Exactly these 29 use cases, no others:
- Shared: Log In
- Customer: Register, View Wallet and History, Top Up Wallet,
  View Billers and Required Fields, Run Bill Inquiry, Pay Bill,
  Request Refund
- Agent: Pay Bill on Behalf of Customer, Top Up Customer Wallet with Cash
- Admin: Manage Billers and Services, Upgrade Customer to Verified,
  Edit Fees and Limits, View Daily Totals
- Support Employee: Search Payment by Reference, Block and Unblock Account,
  Approve Refund, Review Reconciliation Report
- System-level: Calculate Fee, Check Idempotency Key, Check Fraud Rules,
  Hold Funds, Send Notification, Retry Failed Notification,
  Credit Agent Commission, Refund Failed Payment,
  Re-query Unknown Payment, Receive TopUpNet Callback,
  Run Nightly Reconciliation
</use_cases>

<clarifications>
- Check Fraud Rules covers all payment checks: daily limit, minimum and
  maximum single payment, velocity (payments per minute) and blocked account.
  Do not draw these as separate use cases.
- Refund Failed Payment is automatic (the hold is released after a failure).
  Request Refund and Approve Refund are a different flow, for a payment that
  already completed. Keep them separate.
- Log In is one use case shared by the four human actors.
</clarifications>

<relationships>
Associations with primary actors:
- Customer: Register, Log In, View Wallet and History, Top Up Wallet,
  View Billers and Required Fields, Run Bill Inquiry, Pay Bill,
  Request Refund.
- Agent: Log In, Pay Bill on Behalf of Customer,
  Top Up Customer Wallet with Cash.
- Admin: Log In, Manage Billers and Services, Upgrade Customer to Verified,
  Edit Fees and Limits, View Daily Totals.
- Support Employee: Log In, Search Payment by Reference,
  Block and Unblock Account, Approve Refund, Review Reconciliation Report.

Include relationships (the base use case always runs the included one):
- Run Bill Inquiry includes Calculate Fee.
- Pay Bill includes Run Bill Inquiry, Check Idempotency Key,
  Check Fraud Rules, Hold Funds and Send Notification.
- Pay Bill on Behalf of Customer includes Pay Bill and
  Credit Agent Commission.

Extend relationships (optional behaviour that happens only on a condition):
- Refund Failed Payment extends Pay Bill (condition: biller refuses).
- Re-query Unknown Payment extends Pay Bill (condition: biller times out).
- Receive TopUpNet Callback extends Pay Bill (condition: TopUpNet answers
  asynchronously).
- Retry Failed Notification extends Send Notification (condition: delivery
  fails, up to 3 retries).

Associations with secondary actors:
- ElectroCo and AquaCo: Run Bill Inquiry, Pay Bill,
  Run Nightly Reconciliation.
- TopUpNet: Pay Bill, Receive TopUpNet Callback, Run Nightly Reconciliation.
  TopUpNet is NOT associated with Run Bill Inquiry.
- SMS/Push Provider: Send Notification, Retry Failed Notification.
- Scheduler: Run Nightly Reconciliation, Re-query Unknown Payment,
  Retry Failed Notification.
- Support Employee: Review Reconciliation Report (it shows the output of
  Run Nightly Reconciliation).
</relationships>

<constraints>
- Use only the actors and use cases listed above. Do not add others.
- Draw one system boundary rectangle named "PayLink" around all use cases.
  Actors stay outside it. Use left to right direction.
- Add a note inside the boundary: "Every balance change creates a ledger
  entry. Every money movement and admin action is written to the audit log."
- Keep use case names exactly as written, so they match the other diagrams.
</constraints>

<output_format>
PlantUML code only.
</output_format>
```

**Summary of answer:** Generated PlantUML code covering the 29 use cases, actors, include/extend relationships, and the ledger/audit note.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** The AI gave a correct use case diagram for the problem and followed the instructions in the prompt.

---

## User Stories (FR-1 to FR-7)

**Date:** 2026-11-24  
**Author:** Ahmed Sameh  
**Stage:** Requirements (User Stories)  
**Tool and model:** Claude Sonnet 5.5  
**Purpose:** Writing the User Stories.

**Prompt:**

```text
<role>
You are a senior business analyst writing requirements for a payment backend.
</role>

<context>
PayLink is a bill-payment and wallet backend in Egypt (like Fawry). Customers
pay electricity, water and mobile bills from a wallet that has an available
balance and a held balance. Every money movement creates a ledger entry, and a
balance is computed from its ledger entries, never overwritten. Basic accounts
have a 5,000 EGP daily payment limit and verified accounts 30,000 EGP; these
values are configuration, not code. Agents are shops that can top up a
customer's wallet with cash. Billers have required input fields (for example a
meter number or a phone number) and a minimum and maximum amount. All money
uses exact decimals in EGP.
</context>

<decisions>
- A customer is identified by a unique phone number.
- A new customer always starts with the basic verification level.
- An Admin upgrades a customer to verified.
- Disabled billers cannot be paid and are not shown to customers.
- Every admin action and every money movement is written to the audit log.
</decisions>

<task>
Write user stories for these requirements:
FR-1 A customer can register and has a basic verification level (Must)
FR-2 A customer can be upgraded to verified, which raises limits (Should)
FR-3 A customer can view wallet balance (available and held) and transaction
history (Must)
FR-4 A customer can top up the wallet (simulated card or agent cash) (Must)
FR-5 Every balance change creates a ledger entry; balances are computed from
     the ledger (Must)
FR-6 An admin can add, edit and disable billers and services (Must)
FR-7 A customer can see the list of billers and the input fields each
     requires (Must)
</task>

<constraints>
- One story per FR, numbered US-1 to US-7.
- Format: "As a <role>, I want <goal>, so that <benefit>".
- 3 acceptance criteria per story in Given/When/Then, each testable with a
  concrete value, and at least one failure case per story.
- FR-5 is a system-level rule: write it as "Given any operation that changes a
  balance", not as a customer action.
- Do not invent features that are not in the list.
- Use these terms exactly: wallet, available balance, held balance, ledger
  entry, verification level.
</constraints>

<output_format>
Markdown.
</output_format>
```

**Summary of answer:** Generated seven structured user stories (US-1 to US-7), with priorities and three Given/When/Then acceptance criteria each.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** The user stories were correct and matched the problem given in the assignment.

---

## Performance NFRs

**Date:** Not specified in the supplied entry  
**Author:** Ahmed Sameh  
**Stage:** Requirements (Performance NFRs)  
**Tool and model:** Claude Sonnet 5.5  
**Purpose:** Writing the Performance NFRs.

**Prompt:**

```text
<role>
You are a senior quality engineer writing non-functional requirements.
</role>

<context>
PayLink is a Java Spring Boot bill-payment and wallet backend with mock billers
(ElectroCo is fast, AquaCo takes 2 to 4 seconds). The brief requires 100
payments per second sustained for 1 minute. The velocity rule allows 5 payments
per 60 seconds per account.
</context>

<task>
Write the Performance NFRs only: sustained throughput, payment latency, bill
inquiry latency for ElectroCo, and slow-biller isolation (a slow AquaCo must not
slow ElectroCo).
</task>

<constraints>
- Exactly 4 requirements, numbered NFR-P1 to NFR-P4.
- Each has a number, a measurement method and a priority (Must, Should or Could).
- Throughput and isolation targets come from the brief; latency targets are
  team assumptions and must be marked as such.
- Exclude biller time from payment latency.
- Add 2 or 3 short notes on test setup (for example, use many test accounts so
  the velocity rule does not block the load test).
</constraints>

<output_format>
Markdown
</output_format>
```

**Summary of answer:** Generated four Performance NFRs (NFR-P1 to NFR-P4) covering sustained throughput, payment latency, ElectroCo inquiry latency, and slow-biller isolation, with measurement methods, priorities, and test setup notes.

**Verdict (accepted, fixed, rejected) and why:** **Accepted.**

---

## User Stories and NFRs (FR-22 to FR-28)

**Date:** 2026-11-25  
**Author:** Abdelkareem Ahmed  
**Stage:** Requirements (User Stories & NFRs)  
**Tool and model:** Gemini

**Prompt:** Act as a Senior Business Analyst for PayLink. Write Given/When/Then acceptance criteria for FR-22 to FR-28 (notifications, 3-retry rule, dynamic fee/limit config, immutable audit logs, daily reconciliation, completed payment refund request, and admin daily totals) plus measurable NFRs for Auditability and Testability (70% domain coverage).

**Summary of answer:** Generated structured user stories (US-22 to US-28), measurable NFR tables (NFR-A1/A2, NFR-T1/T2), and ambiguity decisions.

**Verdict (accepted, fixed, rejected) and why:** **Accepted (with minor formatting alignment):** Aligned story numbering and table columns with the team's unified `requirements.md` template.

---

## Failed Payment Refund Sequence Diagram

**Date:** 2026-11-25  
**Author:** Abdelkareem Ahmed  
**Stage:** Design (Sequence Diagram)  
**Tool and model:** Gemini

**Prompt:** Generate a PlantUML sequence diagram for PayLink showing how a failed bill payment is refunded back to the customer's wallet and how the customer is notified.

**Summary of answer:** The first draft allowed a direct transition from `Unknown` to `Refunded` and updated a `wallet.balance` column directly before sending an SMS.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** Rejected the first output because it violated two core brief rules: (1) `Unknown` payments must never be auto-refunded without confirming non-receipt, and (2) balances must never be overwritten directly. The prompt was refined to enforce `SentToBiller/Unknown -> Failed -> Refunded`, append double `HOLD_RELEASE` ledger entries, write an audit record, and run 3 SMS retries asynchronously.

---

## Database ERD

**Date:** 2026-11-25  
**Author:** Abdelkareem Ahmed  
**Stage:** Design (Database ERD)  
**Tool and model:** Gemini

**Prompt:** Design a relational database ERD in PlantUML for PayLink with at least 10 tables covering users, wallets, ledger entries, billers, fee rules, payments, state history, notifications, audit logs, and nightly reconciliation.

**Summary of answer:** Generated a 10-table ERD, but used `FLOAT` for monetary amounts and stored `available_balance` and `held_balance` as mutable columns in `wallets`.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** Rejected `FLOAT` (the brief requires exact decimal types) and mutable balance columns (the brief requires deriving balances from ledger entries). The prompt was refined to use `DECIMAL(12,2)`, compute balances from `ledger_entries` buckets (`AVAILABLE` / `HELD`), and include `system_configs`, `refund_requests`, and `reconciliation_discrepancies` (13 tables total).

---

## GitHub Actions CI Workflow

**Date:** 2026-11-25  
**Author:** Abdelkareem Ahmed  
**Stage:** DevOps (CI/CD)  
**Tool and model:** Gemini

**Prompt:** Write a GitHub Actions workflow `.github/workflows/ci.yml` for a Java 21 Maven Spring Boot backend that runs on every push and pull request to build, lint with Checkstyle, run unit tests, and verify the Docker build.

**Summary of answer:** Produced a GitHub Actions workflow using `actions/setup-java@v4` (Temurin 21), Maven caching, `compile`, `checkstyle:check`, `test`, and `docker build`.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** It satisfies the Phase 1 CI requirements (`build`, `lint`, and at least one test on every push) and matches the repository's `Dockerfile`.

---

## Architecture Design

**Date:** 2026-11-24
**Author:** Ahmed Osama  
**Stage:** Design (Architecture Diagram)  
**Tool and model:** Claude (initial draft; model/version not specified); ChatGPT – GPT-6 (review and refinement)

**Initial prompt (reconstructed):** Create a simple PlantUML architecture diagram for PayLink using Java 21, Spring Boot and SQL Server. Show the users, main business modules, external billers, notification providers, scheduler and database. Keep everything in one Spring Boot application and make the diagram easy to understand.

**Summary of first answer:** Claude produced a simple component-based diagram with REST controllers, business modules, a queue-like event component, a scheduler, shared audit/configuration, SQL Server, and external biller and notification connections.

**Issues found in the first answer:** The diagram was a useful starting point, but some architecture details were missing or unclear:
- It did not show the four required layers: Presentation, Application, Domain and Infrastructure.
- It represented the Phase 1 Spring events as a queue, although the team is using in-process Spring Application Events in Phase 1.
- It did not make the module-owned repository contracts clear or separate them from the Biller Gateway, Notification Provider and Settlement File ports.
- It did not clearly show that billers provide the daily settlement files and PayLink reads them for Reconciliation.
- It did not state that each business module has its own package, public interface and tests.

**Improved prompt (reconstructed):** Keep the diagram simple, but show PayLink as one Java 21 / Spring Boot application with four layers: Presentation, Application, Domain and Infrastructure. Include the eight business modules. Show one repository contract per module and separate Biller Gateway, Notification Provider, Settlement File and Event Publisher ports. Group the infrastructure adapters, and show that each adapter implements its matching port. Make it clear that Phase 1 uses in-process Spring Application Events, that billers provide the settlement files which PayLink reads, and that adding a biller requires a new adapter and configuration only. Keep the main dependencies readable and do not add microservices.

**Summary of revised answer:** The revised PlantUML diagram shows one Spring Boot application with the four layers, the eight business modules, grouped module-owned ports, and separate SQL, biller, notification, settlement-file and Spring Events adapters. It shows the correct settlement-file direction and the Phase 1 event approach while keeping the diagram grouped and easier to follow.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** The first diagram was simple, but it did not show the required layers and integration boundaries clearly. The refined version adds those missing details without returning to the earlier crowded diagram. The prompts above are reconstructed summaries of the actual Claude draft and the subsequent review, not verbatim transcripts.

---

## Domain Class Diagram

**Date:** 2026-11-24
**Author:** Ahmed Osama  
**Stage:** Design (Domain Class Diagram)  
**Tool and model:** Claude (initial draft; model/version not specified); ChatGPT – GPT-6 (review and refinement)

**Initial prompt (reconstructed):** Create a simple PlantUML Domain Class Diagram for PayLink. Include the main business concepts such as users, wallets, payments, billers, fees, fraud checks, notifications and reconciliation. Keep the diagram readable and easy to discuss.

**Summary of first answer:** Claude produced a diagram with users, wallets, payments, billers, fee strategies, fraud rules, notifications and reconciliation. It also included classes such as `PayBillService`, `RetryUnknownCommand`, `BillerGatewayFactory`, biller adapters, `NotificationService` and `PaymentObserver`.

**Issues found in the first answer:** The first diagram mixed business-domain concepts with application and infrastructure implementation details. It also missed or did not clearly represent some business concepts:
- `PayBillService`, `RetryUnknownCommand`, `BillerGatewayFactory`, biller adapters, `NotificationService` and `PaymentObserver` describe implementation responsibilities rather than the main business entities in this diagram. The first draft also included `PaymentState`, `FeeStrategy` and `FraudRule` abstractions; these were left out of the simplified conceptual diagram, while the business payment states, fee rules and fraud policies remain represented.
- Wallet top-ups, funds holds, promotions, commissions, settlement files and settlement records were not represented as proper domain concepts.
- Required biller input fields were shown only as a list, rather than as their own `RequiredInputField` concept.
- Ledger entries did not clearly distinguish the AVAILABLE and HELD buckets or CREDIT and DEBIT directions.
- Refund requests were not linked to the customer who submits them.
- Velocity blocks and support blocks were not clearly distinguished.

**Improved prompt (reconstructed):** Revise the diagram and keep it focused on PayLink's business entities, value objects and relationships. Add wallet top-ups, funds holds, promotions, commissions, settlement files and settlement records. Represent required biller fields as `RequiredInputField`; link each refund request to its payment and customer; and show ledger bucket and direction so available and held balances can be derived from ledger entries. Distinguish temporary velocity blocks from support blocks. Remove application services, commands, factories, gateway interfaces, adapters and notification implementation classes. Keep the payment lifecycle and the separate FR-27 refund-request workflow consistent with the requirements. Use a `Money` value object based on `BigDecimal`.

**Summary of revised answer:** The revised diagram groups the domain classes by PayLink module. It includes AccountHolder, Customer, Agent, Wallet, LedgerEntry, FundsHold, WalletTopUp, BillerService, RequiredInputField, Payment, PaymentHistory, RefundRequest, FeeRule, Promotion, Commission, fraud policies, Notification, AuditLogEntry, SettlementFile, SettlementRecord, ReconciliationReport, ReconciliationDifference and the `Money` value object. It also shows their main relationships and notes for the payment lifecycle, ledger balances, audit records and FR-27 ambiguity.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** The first diagram was a useful start, but it mixed implementation classes with domain concepts and left out important business entities and relationships. The refined version corrects those omissions while keeping the model focused on the business domain. The prompts above are reconstructed summaries of the Claude draft and the subsequent review, not verbatim transcripts.

---

**Record note:** 1–7 and 10 retain the information supplied in the team record. Entries 8 and 9 describe the initial Claude diagrams and the later corrections. Their prompt wording is identified as reconstructed rather than presented as verbatim chat transcripts.

---

## Docker Compose and Spring Boot Build Files

**Date:** 2026-11-24
**Author:** Ahmed Osama  
**Stage:** DevOps (Docker Compose / Application Build)  
**Tool and model:** Claude (model/version not specified)

**Prompt (reconstructed from the user's recollection):** Create a `docker-compose.yml` for the PayLink Spring Boot application and its database, with the application built from the project files.

**Issue in the first answer:** The Compose configuration was provided, but the project did not yet contain all the files needed by the Docker build context. In particular, the Maven `pom.xml` and Java application source files were missing, so the application image could not be built. The issue was not necessarily the Compose syntax itself; the application project files required by the Dockerfile were incomplete.

**Improved prompt (reconstructed):** Provide the missing files required to build the Spring Boot application, including the Maven `pom.xml` and Java source files. Give each file's exact name and path, and make sure they match the existing Dockerfile and Docker Compose build context so the application can be built.

**Summary of answer:** The follow-up answer supplied the missing Maven and Java project files. According to the user's recollection, the application then built successfully with the Compose setup.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** The first response did not include the complete application project needed for the configured Docker build. The follow-up request clarified that the required source and build files had to be supplied as well as the Compose configuration. This entry is a reconstruction from the user's recollection, not a verbatim transcript; the exact Claude model and date were not available.

## Entry 11 — Biller Catalog Module Implementation

**Contributor:** Ahmed Osama 
**Phase:** Phase 2  
**Module:** Biller Catalog  
**Task:** Implementing and improving biller and service management.

**Prompt:**

"Inspect the existing PayLink Spring Boot codebase and implement the Biller Catalog functionality consistently with the current layered/hexagonal modular monolith architecture. The module should support retrieving available billers and their services, checking whether a biller or service is active, validating transaction amount limits, and validating required customer input fields before payment initiation. Keep business validation inside the appropriate domain/application layers, expose functionality through REST controllers, and avoid direct dependencies on other modules' repositories or JPA entities. Reuse the existing DTOs, entities, and persistence conventions where possible. Add unit tests for inactive billers, inactive services, invalid amounts, missing required fields, and successful biller lookup. Do not introduce duplicate models or unrelated architectural changes."

**AI Output:**

The AI inspected the existing module structure and proposed/implemented catalog use cases, service validation, REST API integration, and unit tests following the existing project conventions.

**Evaluation / Verdict:**

Accepted with modifications. The implementation was reviewed against the existing payment and catalog contracts. Additional checks were required to ensure that validation results were compatible with the payment initiation flow and that inactive services could not be used.

---

## Entry 12 — Fee Calculation and Commission Rules

**Contributor:** Ahmed Osama  
**Phase:** Phase 2  
**Module:** Fees & Commissions  
**Task:** Implementing fee calculation rules and agent commission handling.

**Prompt:**

"Review the existing PayLink fee calculation module and improve it to support fixed fees, percentage-based fees with minimum amounts, and tiered fees. Apply the configured fee rule based on the biller/service type and calculate the final fee using BigDecimal or the existing Money value object. Include promotion handling so that eligible promotions can reduce or waive the service fee, and calculate the agent commission according to the configured commission percentage. Do not use floating-point arithmetic. Preserve currency consistency and define rounding behaviour explicitly. Integrate the calculation through the existing application layer instead of adding fee formulas directly to payment controllers. Add tests for fixed fees, percentage minimums, tier boundaries, promotions, zero-fee cases, and commission calculations."

**AI Output:**

The AI reviewed the fee module and generated/improved fee calculation strategies, fee selection logic, promotion handling, commission calculations, and corresponding unit tests.

**Evaluation / Verdict:**

Accepted with modifications. The team reviewed decimal precision, minimum fee behaviour, tier boundaries, promotion precedence, and commission calculations. Test cases were added or adjusted to cover important financial edge cases.

---

## Entry 13 — Fraud Checks and Payment Safety

**Contributor:** Ahmed Osama
**Phase:** Phase 2  
**Module:** Fraud Checks  
**Task:** Implementing fraud validation rules and integrating them with payment processing.

**Prompt:**

"Inspect the existing PayLink fraud module and implement the required fraud checks using the current Chain of Responsibility design. The checks should cover blocked accounts, maximum transaction amount, daily transaction limits based on account verification level, and excessive payment velocity. Each rule should return a clear rejection reason and should be independently testable. Ensure that fraud validation occurs before wallet funds are held or a biller request is submitted. Use the existing payment activity and account verification ports instead of accessing another module's repositories directly. Add unit tests for each individual rule, rule ordering, multiple simultaneous violations, and successful validation when no rule rejects the payment. Preserve the existing module boundaries and avoid changing unrelated payment behaviour."

**AI Output:**

The AI inspected the fraud rules and their application-layer integration, then proposed/implemented rule validation and tests for blocked accounts, transaction limits, daily limits, and velocity checks.

**Evaluation / Verdict:**

Accepted with modifications. The team reviewed the order of fraud checks, rejection reasons, verification-level limits, and the interaction with payment initiation. The final behaviour was checked to ensure that rejected payments do not reserve or deduct wallet funds.

---

## Notification Core Module (Phase 2)

**Date:** 2026-12-18  
**Author:** Abdelkareem Ahmed  
**Stage:** Implementation (Notification Module)  
**Tool and model:** Gemini  

**Prompt:** Implement the PayLink Notification core module covering the domain model, message templates, Observer port, and retry dispatcher (initial attempt plus up to 3 retries) using TDD.

**Summary of answer:** Generated 12 main source files under `src/main/java/com/paylink/notification` (domain, `NotificationTemplateEngine`, `PaymentEventObserver`, `NotificationSender`, `NotificationRepository`, and `NotificationDispatcher`) plus 2 JUnit 5 test classes (13 tests total), committed in TDD order (`8a347d6` tests first, then `39b1b72` implementation) on `feature/notification-core`.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** Running `mvn test` passed 160/160 tests including all 13 notification tests, and the PR was opened against `main`.

---

## Biller Integration Module (Phase 2)

**Date:** 2026-12-18  
**Author:** Abdelkareem Ahmed  
**Stage:** Implementation (Biller Integration)  
**Tool and model:** Gemini  

**Prompt:** Build the `biller-integration` module matching `BillerGatewayPort` and the `mock-billers` contracts: ElectroCo v1 (REST/JSON), AquaCo (XML with XXE protection), TopUpNet (async REST plus callback controller), Factory pattern, and 10s timeouts, aligned with Google Java Style.

**Issue in the first answer:** When `TopUpNetCallbackController.java` was copied into the repo, the generic `ResponseEntity>` return type on line 30 (`handleCallback`) was truncated to `ResponseEntity>`, causing `mvn test checkstyle:check` to fail compilation.

**Improved prompt:** Inspect lines 25-34 of `TopUpNetCallbackController.java`, restore the full generic return type cleanly without copy-paste truncation, and re-run `mvn test checkstyle:check`.

**Summary of answer:** Implemented 15 main files and 6 test classes under `integration` (`ElectroCoAdapter`, `AquaCoAdapter`, `TopUpNetAdapter`, `BillerAdapterFactory`, `RoutingBillerGatewayAdapter`, `BillerHttpClient`, `BillerIntegrationConfig`, and `TopUpNetCallbackController`), then restored line 30 of `TopUpNetCallbackController.java` cleanly.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** Restoring the truncated generic type resolved the compilation error, and the `feature/biller-integration` PR was opened against `main`.

---

## ElectroCo API v2 Change Request (Phase 2)

**Date:** 2026-12-18  
**Author:** Abdelkareem Ahmed  
**Stage:** Change Request (ElectroCo API v2)  
**Tool and model:** Gemini  

**Prompt:** Implement the ElectroCo API v2 change request (renamed fields, amounts converted between EGP and piasters using `BigDecimal`, and HMAC-SHA256 request signing) isolated from the rest of the codebase.

**Issue in the first answer:** An earlier `feature/electroco-v2` branch was created directly from `origin/main` (`5c9bbf8`) before `feature/biller-integration` was merged, so `BillerAdapter` and `BillerIntegrationConfig` were missing on that branch.

**Improved prompt:** Delete the unused `feature/electroco-v2` branch, confirm `feature/biller-integration` is up to date with `origin/main`, recreate `feature/electroco-v2` on top of `feature/biller-integration`, and open the PR targeting `feature/biller-integration`.

**Summary of answer:** Added `ElectroCoV2Signer`, `ElectroCoV2Adapter`, and `ElectroCoV2AdapterTest` (test commit first for TDD), and updated `BillerIntegrationConfig` with `paylink.billers.electroco.api-version` (defaulting to `v1`) and `@Qualifier("electroCoAdapter")`, keeping the change request isolated to those 4 files.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** Stacking the branch on top of `feature/biller-integration` kept the change request isolated to ElectroCo and aligned with `origin/main` (`5c9bbf8`).

---

## Message Broker Decision for Notifications (Phase 2)

**Date:** 2026-12-18  
**Author:** Abdelkareem Ahmed  
**Stage:** Architecture (Notifications / Events)  
**Tool and model:** Gemini  

**Prompt:** Determine whether PayLink Phase 2 requires wiring Notifications to a specific external message broker or keeping them decoupled for in-process Spring Events.

**Issue in the first answer:** Earlier planning treated an external broker (RabbitMQ/Kafka/Redpanda) as a likely requirement for Phase 2 Notifications.

**Improved prompt:** Check with teammates whether a specific broker was agreed upon; if not, keep `NotificationDispatcher` decoupled behind `PaymentEventObserver` for Spring Events instead of adding an unagreed broker dependency.

**Summary of answer:** Confirmed with teammates that no specific external broker was required, deferred broker setup, and kept the Observer port decoupled so Spring Events (or a broker later) can attach cleanly during final integration.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** Avoided adding unnecessary infrastructure late in Phase 2 while staying aligned with the team's agreement.

---

## Code Size Review and Style Alignment (Phase 2)

**Date:** 2026-12-18  
**Author:** Abdelkareem Ahmed  
**Stage:** Verification & Review  
**Tool and model:** Gemini  

**Prompt:** Compare Abdelkareem Ahmed's module size against teammates' modules to check for over-engineering and ensure alignment with `origin/main`.

**Summary of answer:** Compared file counts across modules (`catalog`/`fees`/`fraud`/`reconciliation`: 49 main files; `payment`: 29 main files; `notification` + `integration`: 27 main files), explained that longer files stem from HTTP/XML/XXE/error handling and explicit constructors without Lombok, and kept `ObjectMapper` helpers inside each adapter to preserve ElectroCo v2 isolation.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** Confirmed Abdelkareem Ahmed's scope and file layout are proportional to the project, with trade-offs documented for the discussion.

---

## Accounts and Wallets Implementation (Phase 2)

**Date:** Not specified  
**Author:** Ahmed Sameh  
**Stage:** Implementation (Accounts and Wallets)  
**Tool and model:** Claude Sonnet 5.5

**Prompt:**

```text
Act as a senior Spring Boot developer. Implement the Accounts and Wallets modules in the PayLink application using TDD: write the tests first, then the code. Follow the existing project structure and coding style, and do not change unrelated functionality.
```

---

## Application Integration Check (Phase 2)

**Date:** Not specified  
**Author:** Ahmed Sameh  
**Stage:** Integration & Verification  
**Tool and model:** Claude Sonnet 5.5

**Prompt:**

```text
Review the PayLink application and make sure all existing components use the Accounts and Wallets modules correctly and are properly wired to them. Fix any missing or incorrect integrations, then run the relevant tests to verify that everything works without breaking existing functionality.
```

**Issue in the first answer:** The prompt was too general, so the AI did not clearly check and fix every integration between the existing application components and the Accounts and Wallets modules.

**Verdict (accepted, fixed, rejected) and why:** **Rejected:** The answer did not provide a sufficiently complete integration check or clearly verify that the other components used the Accounts and Wallets modules correctly.

---

## Application Integration Fix (Phase 2)

**Date:** Not specified  
**Author:** Ahmed Sameh  
**Stage:** Integration & Verification  
**Tool and model:** Claude Sonnet 5.5

**Prompt:**

```text
<role>
You are a senior Spring Boot developer.
</role>

<context>
PayLink has Accounts and Wallets modules that must be used correctly by the rest of the application.
</context>

<task>
Check the application and connect all components to the Accounts and Wallets modules using their public interfaces.
</task>

<constraints>
- Fix missing or incorrect integrations.
- Do not duplicate account or wallet logic.
- Do not change unrelated functionality.
- Add or update tests, run the Maven test suite, and fix any failures.
</constraints>

<output_format>
Summarize the changes and test results.
</output_format>
```

**Summary of answer:** The AI followed the clearer instructions and focused on connecting the existing application components to the Accounts and Wallets modules, including the integration checks requested in the prompt.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** The revised prompt gave the AI specific integration tasks and clear verification expectations, and the AI followed those instructions.

---

## OpenAPI Documentation (Phase 2)

**Date:** Not specified  
**Author:** Ahmed Sameh  
**Stage:** Documentation (OpenAPI)  
**Tool and model:** Claude Sonnet 5.5

**Prompt:**

```text
<role>
You are a senior Spring Boot developer.
</role>

<context>
PayLink is an existing Spring Boot application.
</context>

<task>
Create OpenAPI documentation for the application's existing REST APIs.
</task>

<constraints>
- Document all endpoints, request and response fields, and error responses.
- Base the documentation on the actual code; do not invent endpoints.
- Follow the existing project structure and do not change API behavior.
</constraints>

<output_format>
Explain how to access the API documentation.
</output_format>
```
