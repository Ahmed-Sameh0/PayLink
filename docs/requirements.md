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

**[TODO D]** Paste US-22 to US-28 here.

| FR | Priority | Topic |
|---|---|---|
| FR-22 | Must | SMS and push on completion and failure |
| FR-23 | Should | Failed notifications retried 3 times, then undelivered |
| FR-24 | Should | Admin edits fee and limit values without redeploy |
| FR-25 | Must | Audit log for every money movement and admin action |
| FR-26 | Should | Daily reconciliation report from settlement file |
| FR-27 | Could | Customer requests refund, support approves |
| FR-28 | Could | Admin views daily totals |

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

**[TODO D]** NFR-A1 (100% of money movements have an audit record with who, when, why), NFR-T1 (at least 70% line coverage on domain logic, measured in CI).

## 5. Priority Summary

Counts follow the brief (28 requirements).

| Priority | Count | FRs |
|---|---|---|
| Must | 19 | 1, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 25 |
| Should | 7 | 2, 17, 19, 21, 23, 24, 26 |
| Could | 2 | 27, 28 |
