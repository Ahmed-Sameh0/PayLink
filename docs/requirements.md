# PayLink – Requirements Pack (Phase 1)
## 1. Problem Summary

PayLink is an Egyptian bill-payment company, similar to Fawry or Vodafone Cash. Customers pay utility bills (electricity, water, mobile, internet) from a digital wallet, either through the mobile app or through agents with a PayLink terminal. PayLink earns a service fee on each payment and pays a commission to agents.

Because PayLink holds customers' money, the new backend must be **correct with money** (no double charges, no negative balances), **easy to extend** with new billers, and **ready for peak load**. Every step of a payment (limits, inquiry, fraud checks, hold, biller call, confirmation, notification, reconciliation) can fail, so the system must handle timeouts, duplicate requests, asynchronous callbacks and unclear biller answers safely.

## 2. Stakeholders

| Stakeholder | Interest |
|---|---|
| Customer | Pays bills quickly, is never charged twice, sees clear failure reasons |
| Agent | Pays on behalf of customers and earns 40% of the service fee as commission |
| Biller (ElectroCo, AquaCo, TopUpNet, NetCo) | Receives correct payments fast and reconciles them daily |
| Admin | Manages billers, fees and limits; views daily totals |
| Support employee | Searches payments, blocks/unblocks accounts, reviews reconciliation differences |
| PayLink management | Fee revenue, customer trust, scalability |
| Regulator | Auditability and safe handling of customer money |

## 3. Functional Requirements – User Stories

Priorities (Must / Should / Could) follow the project brief, section 3.2.

### 3.1 Accounts, Wallet and Catalog (Person A: FR-1 to FR-7)

**US-1 (FR-1, Must)** – As a new customer, I want to register, so that I can own a wallet.
- **Given** valid details and an unused phone number, **when** I register, **then** an account and an empty wallet are created with the *Basic* verification level.
- **Given** a phone number that is already registered, **when** I register, **then** the request is rejected with a clear message.

**US-2 (FR-2, Should)** – As a customer, I want to be upgraded to Verified, so that my daily limit rises from 5,000 to 30,000 EGP.
- **Given** a Basic account, **when** verification is approved, **then** the level becomes Verified and the new limit applies to the next payment.
- **Given** a Basic account that is not approved, **when** its payments in one day exceed 5,000 EGP, **then** the payment is rejected.

**US-3 (FR-3, Must)** – As a customer, I want to view my available and held balance and my transaction history, so that I know where my money is.
- **Given** a wallet with a payment in FundsHeld, **when** I open my wallet, **then** I see the available and held balances separately.
- **Given** several transactions, **when** I request history, **then** they are listed newest first, with pagination.

**US-4 (FR-4, Must)** – As a customer, I want to top up my wallet by simulated card or agent cash, so that I have funds to pay bills.
- **Given** a valid amount, **when** the top-up succeeds, **then** the available balance increases by that amount and a ledger entry is created.
- **Given** an invalid amount (zero or negative), **when** I top up, **then** it is rejected and the balance is unchanged.

**US-5 (FR-5, Must)** – As the business, I want every balance change recorded as a ledger entry, so that balances are always auditable.
- **Given** any top-up, hold, charge or refund, **when** it happens, **then** exactly one ledger entry is created with amount, type, time and reference.
- **Given** a wallet, **when** its balance is calculated, **then** it equals the sum of its ledger entries, and no code overwrites a balance directly.

**US-6 (FR-6, Must)** – As an admin, I want to add, edit and disable billers and services, so that I control what customers can pay.
- **Given** valid biller data, **when** I add a biller, **then** it appears in the catalog with its input fields and min/max amounts.
- **Given** an active biller, **when** I disable it, **then** new payments to it are rejected, while payments already in progress continue normally.

**US-7 (FR-7, Must)** – As a customer, I want to see the list of billers and the input fields each requires, so that I know what to enter.
- **Given** active billers, **when** I open the catalog, **then** I see each biller with its required fields (e.g. meter number, phone number).
- **Given** a disabled biller, **when** I open the catalog, **then** it is not shown.

### 3.2 Payment Flow (Person B: FR-8 to FR-14)

**[TODO B]** Paste US-8 to US-14 here.

| FR | Priority | Topic |
|---|---|---|
| FR-8 | Must | Bill inquiry shows amount, fee and total |
| FR-9 | Must | Pay a bill from the wallet |
| FR-10 | Must | Idempotency key returns the original result |
| FR-11 | Must | Payment follows the life cycle only |
| FR-12 | Must | Funds held before biller call, released on failure |
| FR-13 | Must | Timeout becomes Unknown and is re-queried |
| FR-14 | Must | Asynchronous callbacks accepted, duplicates ignored |

### 3.3 Integration, Fees, Agents and Fraud (Person C: FR-15 to FR-21)

**[TODO C]** Paste US-15 to US-21 here.

| FR | Priority | Topic |
|---|---|---|
| FR-15 | Must | At least 3 billers with different formats |
| FR-16 | Must | Fees follow section 2.6 incl. promotion |
| FR-17 | Should | Agent pays on behalf of customer and earns commission |
| FR-18 | Must | Payments above single or daily limit rejected with reason |
| FR-19 | Should | More than 5 payments in 60 s blocks the account for 10 min |
| FR-20 | Must | Support searches payment by reference, sees history |
| FR-21 | Should | Support blocks and unblocks an account |

### 3.4 Notifications, Audit and Reconciliation (Person D: FR-22 to FR-28)

**US-22 (FR-22, Must)** – As a customer, I want to receive an SMS and a push notification on payment completion and failure, so that I am immediately informed of the outcome and any failure reason.
- **Given** a payment transitions to `Completed`, **when** the confirmation is recorded, **then** the system sends an SMS and a push notification with the payment reference, biller, amount, and updated available balance.
- **Given** a payment transitions to `Failed`, **when** the failure is recorded and the hold is released, **then** the system sends an SMS and a push notification stating the clear failure reason and confirming the funds are available again.
- **Given** a payment completes while the SMS provider is down, **when** sending the SMS fails, **then** the payment remains `Completed` and the SMS is queued for retry without rolling back the payment.

**US-23 (FR-23, Should)** – As a system operator, I want failed SMS and email notifications to be retried 3 times before being marked undelivered, so that temporary provider outages do not cause lost alerts.
- **Given** an SMS or email notification fails to send, **when** the retry mechanism runs, **then** the system retries sending it up to 3 times.
- **Given** all 3 retry attempts fail, **when** the final attempt fails, **then** the notification status is marked as `UNDELIVERED` and the failure reason is logged.
- **Given** a retry attempt succeeds before reaching 3 failures, **when** the provider confirms delivery, **then** the status is marked `SENT` and retries stop.

**US-24 (FR-24, Should)** – As an admin, I want to edit fee and limit values without redeploying the application, so that business rules can be updated quickly in production.
- **Given** an authenticated admin updates service fees, single/daily limits, or promotional zero-fee period dates, **when** the changes are saved, **then** the new configuration takes effect immediately on subsequent inquiries and payments without restarting or redeploying.
- **Given** an invalid configuration value is submitted (e.g. negative fee or minimum limit exceeding maximum limit), **when** the admin saves, **then** the update is rejected with a validation error and previous values remain active.

**US-25 (FR-25, Must)** – As an auditor/admin, I want every money movement and admin action written to an audit log, so that all financial and system changes are fully traceable.
- **Given** any money movement occurs (top-up, hold, hold release, capture, fee credit, agent commission, or refund), **when** the ledger entry is created, **then** an immutable audit record is saved capturing who triggered it, when it occurred (UTC), the amount, affected entity, and why.
- **Given** an admin or support employee performs an action (editing fees/limits, managing billers, blocking/unblocking an account, or approving a refund), **when** the action completes, **then** an audit record is saved with the employee's ID, timestamp, and reason.

**US-26 (FR-26, Should)** – As a support employee, I want the system to produce a daily reconciliation report from each biller's settlement file, so that discrepancies between PayLink and billers are caught and reviewed.
- **Given** a biller's nightly settlement file is processed, **when** reconciliation compares it against PayLink's payment records by reference, **then** a daily reconciliation report is generated listing matched records and any discrepancies.
- **Given** a settlement file lists a payment as paid while PayLink has it as `Failed` (or amounts differ), **when** reconciliation runs, **then** the mismatch is flagged in the discrepancy report for support review without automatically debiting the wallet.

**US-27 (FR-27, Could)** – As a customer, I want to request a refund of a completed payment and have support approve it, so that disputed or erroneous completed payments can be resolved.
- **Given** a payment is in the `Completed` state, **when** the customer submits a refund request with a reason, **then** a refund request is created in `PENDING_APPROVAL` state without changing wallet balances yet.
- **Given** a pending refund request, **when** a support employee approves it, **then** a compensating credit ledger entry returns the amount to the customer's available balance, an audit log entry is recorded, and the customer is notified.
- **Given** a payment is not in `Completed` state (e.g. `Unknown`, `Failed`, or already `Refunded`), **when** a refund is requested, **then** the request is rejected.

**US-28 (FR-28, Could)** – As an admin, I want to view daily totals for payments, fees earned, commissions paid, and failures per biller, so that I can monitor daily financial performance.
- **Given** an authenticated admin queries daily totals for a specific date, **when** the report is generated, **then** the system returns total completed payment volume, total service fees earned, total agent commissions paid, and failure counts grouped by biller.
- **Given** a date with no transactions, **when** the admin queries daily totals, **then** the system returns zeroed totals (`0.00 EGP` and `0` counts) without error.

## 4. Non-Functional Requirements

Each NFR is measurable and verified by a test or report.

### 4.1 Performance (Person A)

| ID | Requirement | Target | Measured by | Priority |
|---|---|---|---|---|
| NFR-P1 | Sustained throughput | 100 payments/s sustained for 60 s (about 6,000 payments), error rate under 1% | k6 or Locust load test against the mock billers; report attached | Must |
| NFR-P2 | Payment endpoint latency (biller time excluded) | p95 under 500 ms | Same load test, mock biller set to fixed fast response | Should |
| NFR-P3 | Bill inquiry latency, ElectroCo | p95 under 1 s | Load test on the inquiry endpoint | Should |
| NFR-P4 | Slow-biller isolation | A slow AquaCo (2 to 4 s) must not reduce ElectroCo throughput below 100 payments/s | Mixed-biller load test (ElectroCo + AquaCo together) | Must |

Notes:
- The 500 ms and 1 s thresholds are team assumptions (see A-3 below); the brief fixes only the 100 payments/s target.
- The load test uses many test accounts so that the velocity rule (5 payments / 60 s per account) does not block the test.
- At 100 payments/s with AquaCo taking 2 to 4 s, hundreds of requests are in flight at once, so biller calls must be non-blocking or run in a bounded worker pool.

### 4.2 Correctness (Person B)

**[TODO B]** NFR-C1 to NFR-C3 (zero double charges, zero negative balances, Unknown never auto-refunded).

### 4.3 Resilience and Modifiability (Person C)

**[TODO C]** NFR-R1 (biller outage does not stop other billers), NFR-M1 (adding a biller touches only Biller Integration and configuration).

### 4.4 Auditability and Testability (Person D)

| ID | Requirement | Target | Measured by | Priority |
|---|---|---|---|---|
| NFR-A1 | Financial auditability | 100% of money movements (every ledger entry) have an immutable audit record with who, when (UTC), and why | Integration tests verifying 1:1 parity between `ledger_entries` and `audit_logs` (0 unlogged movements) | Must |
| NFR-A2 | Administrative auditability | 100% of admin and support actions (config edits, biller changes, account blocks, refund approvals) logged with actor and reason | Integration tests asserting audit record creation on every privileged endpoint | Must |
| NFR-T1 | Domain logic test coverage | At least 70% line coverage on core domain logic (`Payment Processing`, `Wallet & Ledger`, `Fees`, `Fraud Checks`) | Automated JaCoCo coverage report in GitHub Actions CI failing the build below 70% | Must |
| NFR-T2 | Hard-case automated verification | 100% pass rate across automated tests covering all 8 hard cases in brief section 2.7 | Automated test suite executed on every push and pull request in CI | Must |

Notes:
- Audit log records are append-only; application database roles have `INSERT` and `SELECT` privileges on `audit_logs`, with `UPDATE` and `DELETE` revoked.
- Coverage measurement excludes generated boilerplate, DTOs, and configuration classes so the 70% threshold reflects genuine domain logic testing.

## 5. Priority Summary

Counts follow the brief (28 requirements).

| Priority | Count | FRs |
|---|---|---|
| Must | 19 | 1, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 25 |
| Should | 7 | 2, 17, 19, 21, 23, 24, 26 |
| Could | 2 | 27, 28 |

## 6. Ambiguities and Decisions

| ID | Ambiguity / Question | Decision |
|---|---|---|
| D-1 | Section 2.5 defines `Failed -> Refunded` as releasing held funds, while FR-27 allows a customer to request a refund of a `Completed` payment approved by support. | Keep `Failed -> Refunded` strictly for releasing holds on failed payments; model FR-27 as a separate `refund_requests` workflow that creates a compensating credit ledger entry upon support approval. |
| D-2 | Hard Case #7 states the nightly settlement file may list a payment PayLink marked `Failed`, without specifying whether balances change automatically. | Flag the discrepancy in the daily reconciliation report for manual support review rather than automatically debiting a wallet whose hold was already released. |
| D-3 | FR-22 requires both SMS and push notifications, while Section 2.6 specifies 3 retries for failed SMS or email. | Apply the 3-retry policy to SMS and email delivery; log push notification failures asynchronously without blocking payment completion. |
