# PayLink – AI Prompt Log

All team prompts used during Phase 1 are documented in the entries below, including initial flawed AI outputs and how prompts were refined to satisfy PayLink's financial and architectural constraints.

### Entry 1

**Date:** 2026-11-24

**Author:** Ahmed Sameh (Person A)

**Stage:** Design (Use Case Diagram)

**Tool and model:** Claude Sonnet 5.5

**Prompt:** Act as a senior software analyst using UML. Generate a PlantUML use-case diagram for PayLink with 4 primary actors (Customer, Agent, Admin, Support Employee), 5 secondary actors (ElectroCo, AquaCo, TopUpNet, SMS/Push Provider, Scheduler), and 29 exact use cases with `<<include>>` and `<<extend>>` relationships inside a single system boundary. *(Full XML prompt in Appendix below)*

**Summary of answer:** Generated clean PlantUML use-case diagram code covering all 29 use cases, actors, include/extend relationships, and the ledger/audit note.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** The AI produced an accurate use-case diagram matching the problem domain and followed all structural constraints.

---

### Entry 2

**Date:** 2026-11-24

**Author:** Ahmed Sameh (Person A)

**Stage:** Requirements (User Stories)

**Tool and model:** Claude Sonnet 5.5

**Prompt:** Act as a senior business analyst writing requirements for a payment backend. Write user stories US-1 to US-7 for FR-1 to FR-7 with 3 testable Given/When/Then acceptance criteria per story (including failure cases) using exact domain terms (`wallet`, `available balance`, `held balance`, `ledger entry`, `verification level`). *(Full XML prompt in Appendix below)*

**Summary of answer:** Generated 7 structured user stories (`US-1` to `US-7`) with priorities and 3 testable Given/When/Then criteria each.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** User stories are accurate, testable, and align with the assignment requirements and business rules.

---

### Entry 3

**Date:** 2026-11-25

**Author:** Ahmed Sameh (Person A)

**Stage:** Requirements (NFR Performance)

**Tool and model:** Claude Sonnet 5.5

**Prompt:** Act as a senior quality engineer writing non-functional requirements. Write exactly 4 Performance NFRs for PayLink (NFR-P1 to NFR-P4): sustained throughput, payment latency (biller time excluded), ElectroCo bill inquiry latency, and slow-biller isolation, each with a number, measurement method and priority, marking latency targets as team assumptions. *(Full XML prompt in Appendix below)*

**Summary of answer:** Generated a table of 4 measurable Performance NFRs (P1 throughput 100 payments/s for 60 s with under 1% errors, P2 payment p95 latency, P3 ElectroCo inquiry p95 latency, P4 slow-AquaCo isolation) with measurement methods, priorities and test-setup notes.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** Checked that each NFR has a number, a measurement method and a priority, that the 100 payments/s target matches the brief, that the 500 ms and 1 s latency targets are marked as team assumptions (decision D-8), and that the notes mention using many test accounts so the velocity rule (5 payments / 60 s) does not block the load test.

---

### Entry 4

**Date:** 2026-11-25

**Author:** Abdelkareem Ahmed (Person D)

**Stage:** Requirements (User Stories & NFRs)

**Tool and model:** Gemini

**Prompt:** Act as a Senior Business Analyst for PayLink. Write Given/When/Then acceptance criteria for FR-22 to FR-28 (notifications, 3-retry rule, dynamic fee/limit config, immutable audit logs, daily reconciliation, completed payment refund request, and admin daily totals) plus measurable NFRs for Auditability and Testability (70% domain coverage).

**Summary of answer:** Generated structured user stories (`US-22` to `US-28`), measurable NFR tables (`NFR-A1/A2`, `NFR-T1/T2`), and ambiguity decisions.

**Verdict (accepted, fixed, rejected) and why:** **Accepted (with minor formatting alignment):** Aligned story numbering and table columns with the team's unified `requirements.md` template.

---

### Entry 5

**Date:** 2026-11-25

**Author:** Abdelkareem Ahmed (Person D)

**Stage:** Design (Sequence Diagram)

**Tool and model:** Gemini

**Prompt:** Generate a PlantUML sequence diagram for PayLink showing how a failed bill payment is refunded back to the customer's wallet and how the customer is notified.

**Summary of answer:** First draft allowed transitioning directly from `Unknown` to `Refunded` and updated a `wallet.balance` column directly before sending an SMS.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** Rejected the first output because it violated two core brief rules: (1) `Unknown` payments must never be auto-refunded without confirming non-receipt, and (2) balances must never be overwritten directly. Refined the prompt to enforce `SentToBiller/Unknown -> Failed -> Refunded`, append double `HOLD_RELEASE` ledger entries, write an audit record, and run 3 SMS retries asynchronously.

---

### Entry 6

**Date:** 2026-11-25

**Author:** Abdelkareem Ahmed (Person D)

**Stage:** Design (Database ERD)

**Tool and model:** Gemini

**Prompt:** Design a relational database ERD in PlantUML for PayLink with at least 10 tables covering users, wallets, ledger entries, billers, fee rules, payments, state history, notifications, audit logs, and nightly reconciliation.

**Summary of answer:** Generated a 10-table ERD, but used `FLOAT` for monetary amounts and stored `available_balance` and `held_balance` as mutable columns in `wallets`.

**Verdict (accepted, fixed, rejected) and why:** **Fixed:** Rejected `FLOAT` (brief mandates exact decimal types) and mutable balance columns (brief requires deriving balances from ledger entries). Re-prompted with strict constraints to use `DECIMAL(12,2)`, compute balances from `ledger_entries` buckets (`AVAILABLE`/`HELD`), and include `system_configs`, `refund_requests`, and `reconciliation_discrepancies` (13 tables total).

---

### Entry 7

**Date:** 2026-11-25

**Author:** Abdelkareem Ahmed (Person D)

**Stage:** DevOps (CI/CD)

**Tool and model:** Gemini

**Prompt:** Write a GitHub Actions workflow `.github/workflows/ci.yml` for a Java 21 Maven Spring Boot backend that runs on every push and pull request to build, lint with Checkstyle, run unit tests, and verify the Docker build.

**Summary of answer:** Produced a GitHub Actions workflow using `actions/setup-java@v4` (Temurin 21), Maven caching, `compile`, `checkstyle:check`, `test`, and `docker build`.

**Verdict (accepted, fixed, rejected) and why:** **Accepted:** Satisfies Phase 1 CI requirements (`build`, `lint`, and at least one test on every push) and matches the repository's `Dockerfile`.

---

## Full Prompt Archive (Verbatim Multi-Line Prompts)

### Entry 1 – Use Case Diagram (Ahmed Sameh)
```xml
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
  entry. Every money movement and admin action is written to the
  audit log."
- Keep use case names exactly as written, so they match the other diagrams.
</constraints>

<output_format>
PlantUML code only, no explanation.
</output_format>
```

### Entry 2 – User Stories FR-1 to FR-7 (Ahmed Sameh)
```xml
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
Markdown. For each story: a heading with ID, FR and priority, the story
sentence, then the three criteria as a list.
</output_format>
```

### Entry 3 – Performance NFRs (Ahmed Sameh)
```xml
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
Markdown table with columns: ID, Requirement, Target, Measured by, Priority.
Then a short "Notes" list. No other text.
</output_format>
```