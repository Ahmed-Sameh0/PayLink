# PayLink – Requirements Pack (Phase 1)
## 1. Problem Summary

PayLink is an Egyptian payment company, similar to Fawry, that lets customers pay their bills online or through terminals.

Because PayLink holds customers' money, the most important property of the system is correctness: a customer must never be charged twice and a balance must never go negative.

Each payment passes through inquiry, fee calculation, fraud check, a hold on the funds, a call to the biller and a notification, and any of these steps can fail or time out. The system must handle failure safely, for example by keeping money held when the biller's answer is unknown and refunding only when it is sure the biller did not receive the payment.

We are building the system in Java with the Spring Boot backend framework, and using GitHub Actions for the CI/CD pipeline.

## 2. Stakeholders

| Stakeholder | What they want |
|---|---|
| Customer | Fast, correct payments; never charged twice; clear status and receipts |
| Agent | Pay on behalf of customers; commission when the payment completes |
| Admin | Manage billers, fees and limits; view daily totals |
| Support employee | Search a payment and its history; block or unblock accounts; review reconciliation differences |
| Biller (ElectroCo, AquaCo, TopUpNet; NetCo optional) | Be paid correctly; matching settlement records |
| Regulator | Auditable records of every money movement and admin action |

## 3. Functional Requirements – User Stories

Priorities (Must / Should / Could) follow the project brief, section 3.2.

### 3.1 Accounts, Wallet and Catalog (Person A: FR-1 to FR-7)

**US-1 (FR-1, Must) – Register**
As a new customer, I want to register with my phone number, so that I get a wallet and can pay bills.
- **Given** a phone number that is not registered, **when** I submit valid registration details, **then** a customer account is created with the basic verification level and a wallet with an available balance of 0.00 EGP and a held balance of 0.00 EGP.
- **Given** a phone number that is already registered, **when** I try to register with it, **then** the request is rejected with a "phone number already registered" error and no second account is created.
- **Given** a registration request with a missing or invalid phone number, **when** I submit it, **then** the request is rejected with a validation error and nothing is stored.

**US-2 (FR-2, Should) – Upgrade to verified**
As an admin, I want to upgrade a customer to the verified level, so that the customer gets the higher daily limit.
- **Given** a customer with the basic verification level, **when** I upgrade the customer, **then** the verification level becomes verified and the daily payment limit becomes 30,000 EGP instead of 5,000 EGP.
- **Given** a customer who is already verified, **when** I upgrade the customer again, **then** the request is rejected as already verified and nothing changes.
- **Given** a successful upgrade, **when** it completes, **then** an audit log entry records who made the change, when, and the old and new levels.

**US-3 (FR-3, Must) – View balance and history**
As a customer, I want to see my available balance, held balance and transaction history, so that I know how much I can spend and what happened to my money.
- **Given** a wallet with 1,000.00 EGP available and a payment of 352.50 EGP in progress, **when** I view my wallet, **then** I see the available balance and the held balance as two separate amounts, matching the sum of the ledger entries for each.
- **Given** a wallet with several ledger entries, **when** I view my history, **then** I see them newest first, each with date, type, amount and the reference of the related payment or top-up.
- **Given** another customer's wallet, **when** I try to view its balance or history, **then** the request is rejected as unauthorized.

**US-4 (FR-4, Must) – Top up the wallet**
As a customer, I want to top up my wallet by simulated card or by cash at an agent, so that I have funds to pay bills.
- **Given** a valid simulated card top-up of 500.00 EGP, **when** it succeeds, **then** one ledger entry of 500.00 EGP is created and my available balance increases by 500.00 EGP.
- **Given** an agent receives 200.00 EGP cash from a customer, **when** the agent submits the top-up for that customer, **then** one ledger entry of 200.00 EGP is created for the customer's wallet and the top-up is linked to the agent.
- **Given** a top-up that fails (for example a declined simulated card) or an amount of 0 or less, **when** the request is processed, **then** it is rejected, no ledger entry is created and the balance is unchanged.

**US-5 (FR-5, Must) – Ledger entries for every balance change**
As the system, I want every balance change recorded as a ledger entry, so that balances are always provable and never overwritten.
- **Given** any operation that changes a balance (top-up, hold, charge, release, refund, fee or commission), **when** it completes, **then** at least one ledger entry exists with amount, type, wallet, related reference and timestamp.
- **Given** any wallet, **when** its balance is calculated, **then** the available and held balances each equal the sum of that wallet's ledger entries, and no code path updates a balance without a ledger entry.
- **Given** an operation that fails halfway, **when** it is rolled back, **then** no partial ledger entries remain and the sum of the entries is unchanged.

**US-6 (FR-6, Must) – Manage billers and services**
As an admin, I want to add, edit and disable billers and their services, so that the catalog stays correct without changing the code.
- **Given** valid details (biller name, service type, required input fields, minimum and maximum amount), **when** I add a biller service, **then** it is saved as active and appears in the catalog.
- **Given** an active biller, **when** I disable it, **then** it is hidden from customers and any payment to it is rejected with a "biller disabled" reason, while the payment history stays unchanged.
- **Given** a request with a minimum amount greater than the maximum amount, or a duplicate biller name, **when** I submit it, **then** it is rejected with a validation error, and every successful add, edit or disable is written to the audit log.

**US-7 (FR-7, Must) – See billers and required fields**
As a customer, I want to see the list of billers and the input fields each requires, so that I know what to enter before paying.
- **Given** active billers and services, **when** I open the biller list, **then** I see each biller with its service type and required fields (for example "meter number" for electricity, "phone number" for mobile top-up).
- **Given** a biller that has been disabled, **when** I open the biller list, **then** it does not appear.
- **Given** a biller that does not exist or is disabled, **when** I request its required fields directly, **then** the request is rejected with a "not found" error.

### 3.2 Payment Flow (Person B – Adham: FR-8 to FR-14)

| FR | Priority | Topic |
|---|---|---|
| FR-8 | Must | Bill inquiry shows amount, fee and total |
| FR-9 | Must | Pay a bill from the wallet |
| FR-10 | Must | Idempotency key returns the original result |
| FR-11 | Must | Payment follows the life cycle only |
| FR-12 | Must | Funds held before biller call, released on failure |
| FR-13 | Must | Timeout becomes Unknown and is re-queried |
| FR-14 | Must | Asynchronous callbacks accepted, duplicates ignored |

**US-8 (FR-8, Must) – Bill Inquiry**
As a customer, I want to run a bill inquiry and see the bill amount, service fee, and total amount before paying, so that I can review the full cost before confirming payment.
- **Given** I have selected a supported biller and provided the required bill information, **when** I request a bill inquiry, **then** the system retrieves the amount due from the biller and displays the bill amount, applicable fee, and total before payment.
- **Given** the biller cannot provide a valid inquiry result or returns an error, **when** I request a bill inquiry, **then** the system informs me that the inquiry could not be completed and does not present an unverified amount as payable.

**US-9 (FR-9, Must) – Pay a Bill from Wallet**
As a customer, I want to pay an inquired bill using my wallet, so that the bill can be paid without using another payment method.
- **Given** I have a valid bill inquiry and sufficient available wallet funds for the total amount, **when** I confirm the payment, **then** the system processes the payment using the payment lifecycle and the biller integration, and returns the resulting payment status.
- **Given** my available wallet funds are insufficient for the total amount, **when** I confirm the payment, **then** the payment is rejected and no biller payment is submitted.

**US-10 (FR-10, Must) – Idempotent Payment Request**
As a customer, I want a repeated request with the same idempotency key to return the original result, so that a retry does not create a duplicate payment or charge.
- **Given** a payment request with an idempotency key has already been processed, **when** the same request is submitted again with the same key, **then** the system returns the original payment result and does not create another payment or charge.
- **Given** an idempotency key has already been used with different payment details, **when** a request with that key and different details is submitted, **then** the system rejects the conflicting request rather than treating it as a new payment.

**US-11 (FR-11, Must) – Enforce the Payment Lifecycle**
As the system, I want every payment to follow only the lifecycle transitions defined in the project specification, so that payment states remain valid and consistent.
- **Given** a payment is Initiated and the required checks pass with sufficient funds, **when** the system reserves the funds and submits the payment to the biller, **then** the payment follows the permitted transitions Initiated → FundsHeld → SentToBiller.
- **Given** the biller confirms success or failure, or the response times out, **when** the system processes the result, **then** the payment moves only to the permitted resulting state: Completed, Failed, or Unknown, as applicable.
- **Given** a payment is in a final state (Completed, Rejected, or Refunded), **when** a request attempts an invalid state transition, **then** the system does not perform the unauthorized transition.

**US-12 (FR-12, Must) – Hold and Release Wallet Funds**
As the system, I want to hold funds before calling the biller and release the hold when the payment is confirmed as failed, so that reserved money is not spent elsewhere and failed payments do not keep funds unavailable.
- **Given** a payment passes the required checks and the wallet has sufficient available funds, **when** the system is about to call the biller, **then** the required payment amount is held before the biller is called.
- **Given** the biller definitively refuses the payment, **when** the system marks the payment as Failed, **then** the held funds are released and become available again.
- **Given** the biller response times out and the payment becomes Unknown, **when** the system handles the timeout, **then** the hold remains in place until the system can determine the final outcome; it is not automatically refunded.

**US-13 (FR-13, Must) – Handle Payment Timeout and Re-query**
As the system, I want a payment that times out to become Unknown and be re-queried according to the retry rules, so that an uncertain biller outcome is resolved without prematurely returning funds.
- **Given** a live biller has not responded within the 10-second timeout, **when** the timeout is reached, **then** the payment becomes Unknown and the held funds remain held.
- **Given** a payment is Unknown and has not yet been resolved, **when** a scheduled retry becomes due, **then** the system re-queries according to the retry schedule: after 1, 5, and 15 minutes, up to three retries.
- **Given** the retry attempts do not establish the outcome, **when** the retry limit is reached, **then** the payment remains unresolved for reconciliation; the system does not automatically release the hold merely because retries were exhausted.

**US-14 (FR-14, Must) – Process Asynchronous Biller Callbacks**
As the system, I want to accept asynchronous callbacks from TopUpNet and ignore duplicate callbacks, so that the final payment result is recorded once.
- **Given** a TopUpNet payment has been accepted and is awaiting its final result, **when** a valid success or failure callback is received, **then** the system processes the callback and updates the payment through a permitted lifecycle transition.
- **Given** a callback for the same payment and outcome has already been processed, **when** the same callback is received again, **then** the duplicate callback is ignored and does not cause a second completion, charge, or refund.

### 3.3 Integration, Fees, Agents and Fraud (Person C: FR-15 to FR-21)

| FR | Priority | Topic |
|---|---|---|
| FR-15 | Must | At least 3 billers with different formats |
| FR-16 | Must | Fees follow section 2.6 incl. promotion |
| FR-17 | Should | Agent pays on behalf of customer and earns commission |
| FR-18 | Must | Payments above single or daily limit rejected with reason |
| FR-19 | Should | More than 5 payments in 60 s blocks the account for 10 min |
| FR-20 | Must | Support searches payment by reference, sees history |
| FR-21 | Should | Support blocks and unblocks an account |

**US-15 (FR-15, Must) – Support billers with different formats**
As a customer, I want to pay electricity, water and mobile top-up bills from one wallet, so that I do not need a different app for each company.
*Module: Biller Integration*
- **Given** ElectroCo is active and the meter number is valid, **when** the customer runs a bill inquiry, **then** the system calls ElectroCo through its REST/JSON adapter and returns the amount due.
- **Given** AquaCo is active, **when** a payment is sent, **then** it goes out as SOAP-style XML and AquaCo's error codes are mapped to PayLink failure reasons.
- **Given** TopUpNet answers "accepted", **when** no callback has arrived yet, **then** the payment stays `SentToBiller` until the callback says success or failed.
- **Given** a biller is disabled in the catalog, **when** a customer tries to pay it, **then** the payment is refused with a clear "biller unavailable" reason and no money is held.
- **Given** a new biller adapter is added, **when** the application starts, **then** existing billers keep working unchanged.

*Related: hard cases 2, 3, 6, 8. NetCo batch is optional (Could) and not required for this story.*

**US-16 (FR-16, Must) – Fees follow the business rules**
As a customer, I want to see the exact fee before I pay, so that I am not surprised by the total.
*Module: Fees & Commissions*
- **Given** an electricity or water bill of any amount, **when** the fee is calculated, **then** the fee is 2.50 EGP.
- **Given** a mobile top-up of 100.00 EGP, **when** the fee is calculated, **then** the fee is 1.50 EGP (1.5%); **given** a top-up of 50.00 EGP, **then** the fee is 1.00 EGP (minimum).
- **Given** an internet bill of 200.00 EGP, **when** the fee is calculated, **then** the fee is 2.00 EGP; **given** 200.01 EGP, **then** the fee is 4.00 EGP.
- **Given** a promotion period is configured for one biller with start and end dates, **when** a payment to that biller is made inside the period, **then** the fee is 0; **when** it is made outside the period or to another biller, **then** the normal fee applies.
- **Given** any fee calculation, **when** the result is stored, **then** it is an exact decimal rounded HALF_UP to 2 places, never a floating-point value.
- **Given** fee values are changed in configuration, **when** the next payment is calculated, **then** the new values are used without changing code.

*Related: FR-24, FR-8.*

**US-17 (FR-17, Should) – Agent pays on behalf of a customer**
As an agent at a PayLink terminal, I want to pay a bill for a customer and earn a commission, so that I am paid for serving people who come to my shop.
*Module: Payment Processing, Fees & Commissions*
- **Given** an agent is logged in at a terminal and a customer asks to pay a bill, **when** the agent submits the payment for that customer, **then** the payment is recorded with both the customer and the agent.
- **Given** the payment has an agent and a fee of 2.50 EGP, **when** the payment becomes `Completed`, **then** 1.00 EGP (40% of the fee) is credited to the agent's wallet as a ledger entry.
- **Given** the payment becomes `Failed`, `Rejected` or `Refunded`, **then** no commission is credited.
- **Given** a promotion makes the fee 0, **when** the payment completes, **then** the commission is 0.
- **Given** the commission percentage is changed in configuration, **when** the next payment completes, **then** the new percentage is used.

*Related: FR-4 (agent cash), FR-25 (audit).*

**US-18 (FR-18, Must) – Reject payments above the limits**
As a compliance officer, I want payments above the allowed limits to be rejected with a clear reason, so that PayLink stays within its risk rules.
*Module: Fraud Checks*
- **Given** a single payment above 10,000 EGP, **when** it is submitted, **then** it becomes `Rejected` with reason `AMOUNT_ABOVE_MAXIMUM`; **given** an amount below 5 EGP, **then** it becomes `Rejected` with reason `AMOUNT_BELOW_MINIMUM`.
- **Given** a basic account that has already paid 4,800 EGP today, **when** it submits a 300 EGP payment, **then** the payment is `Rejected` with reason `DAILY_LIMIT_EXCEEDED`.
- **Given** a basic account that has paid 4,700 EGP today, **when** it submits a 300 EGP payment (total exactly 5,000), **then** the payment is allowed.
- **Given** a verified account, **when** its daily total would pass 30,000 EGP, **then** the payment is `Rejected` with `DAILY_LIMIT_EXCEEDED`.
- **Given** a payment is rejected by a limit, **then** no funds are held and the customer sees the reason.
- **Given** limit values are edited in configuration, **then** the next payment uses them without a redeploy.

*Related: FR-2, FR-24.*

**US-19 (FR-19, Should) – Velocity rule blocks rapid payments**
As a security analyst, I want an account that makes too many payments too fast to be blocked for a while, so that stolen credentials cannot drain a wallet quickly.
*Module: Fraud Checks*
- **Given** an account made 5 payments in the last 60 seconds, **when** it submits a 6th, **then** the 6th is `Rejected` and the account is blocked for 10 minutes.
- **Given** an account is blocked by the velocity rule, **when** it submits any payment during those 10 minutes, **then** the payment is `Rejected` with reason `ACCOUNT_BLOCKED`.
- **Given** 10 minutes have passed, **when** the account submits a payment, **then** the payment is evaluated normally.
- **Given** a payment request is a repeat with the same idempotency key, **when** it is received, **then** it does not count again toward the velocity limit.
- **Given** the window (60 s), count (5) and block time (10 min) are in configuration, **then** changing them needs no code change.

*Related: hard case 1, FR-10.*

**US-20 (FR-20, Must) – Support searches a payment by reference**
As a support employee, I want to search a payment by its reference and see its full history, so that I can answer customer complaints quickly.
*Module: Payment Processing*
- **Given** a payment reference that exists, **when** support searches it, **then** the system returns the payment details: customer, biller, amount, fee, total, current state and biller reference.
- **Given** the same payment, **then** the result also shows every state change in order with time and reason (for example Initiated, FundsHeld, SentToBiller, Unknown, Completed).
- **Given** a reference that does not exist, **when** support searches it, **then** the system answers "not found" without an error page.
- **Given** a user who is not support or admin, **when** they call the search, **then** access is denied.
- **Given** a payment is in `Unknown`, **then** the history shows that and the number of re-query attempts made.

*Related: FR-11, FR-13, FR-25.*

**US-21 (FR-21, Should) – Support blocks and unblocks an account**
As a support employee, I want to block and unblock a customer account, so that I can stop suspicious activity and restore normal service.
*Module: Accounts & Wallet*
- **Given** an active account, **when** support blocks it with a reason, **then** the account is marked blocked and the action is written to the audit log with who, when and why.
- **Given** a blocked account, **when** it submits a payment, **then** the payment is `Rejected` with reason `ACCOUNT_BLOCKED`.
- **Given** a blocked account, **when** support unblocks it, **then** the account can pay again immediately, including when the block came from the velocity rule.
- **Given** a blocked account, **then** the customer can still view their balance and history.
- **Given** a user who is not support or admin, **when** they try to block or unblock, **then** access is denied.

*Related: FR-19, FR-25.*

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
- The 500 ms and 1 s thresholds are team assumptions (see D-8 below); the brief fixes only the 100 payments/s target.
- The load test uses many test accounts so that the velocity rule (5 payments / 60 s per account) does not block the test.
- At 100 payments/s with AquaCo taking 2 to 4 s, hundreds of requests are in flight at once, so biller calls must be non-blocking or run in a bounded worker pool.

### 4.2 Correctness (Person B)

**Requirement:** The system must maintain financial correctness under duplicate submissions and concurrent payment requests.

**Measurable target:** Zero double charges and zero negative balances in the concurrency and duplicate tests.

| ID | Requirement | Target | Measured by | Priority |
|---|---|---|---|---|
| NFR-C1 | Duplicate requests | When the same logical payment request is submitted repeatedly with the same idempotency key, exactly one payment and one charge are created; subsequent requests return the original result | Automated duplicate-request test; must show zero duplicate charges | Must |
| NFR-C2 | Concurrent payments | When concurrent payment requests compete for wallet funds that are sufficient for only one request, no more than one request succeeds; the other request(s) are rejected and the wallet never has a negative available balance | Automated concurrent-payment test; must show zero negative wallet balances | Must |
| NFR-C3 | Wallet and ledger consistency | Payment processing preserves consistency between wallet available/held funds and the corresponding ledger records; balances are derived from ledger entries rather than being overwritten independently | Automated tests comparing wallet balances with the sum of ledger entries | Must |

**Verification:** Run automated duplicate-request and concurrent-payment tests. The tests must demonstrate zero duplicate charges and zero negative wallet balances.

### 4.3 Resilience and Modifiability (Person C)

Each requirement is measurable and says how it will be checked. Targets are validated in Phase 2 with automated tests or reports.

#### Resilience

Brief target: *"A biller outage does not stop payments to other billers."*

| ID | Requirement | Metric and target | How it is measured | Priority |
|---|---|---|---|---|
| NFR-RES-1 | A biller outage must not affect payments to other billers | With ElectroCo returning errors for 100% of calls for 5 minutes, at least 99% of AquaCo and TopUpNet payments in the same period still complete normally | Automated test: stop/fail the ElectroCo mock, run payments to the other two, count successes | Must |
| NFR-RES-2 | A slow biller must not block threads of other billers | Each biller has its own bulkhead (thread/concurrency limit, default 20). With AquaCo delayed 4 s under load, ElectroCo p95 response time rises by less than 20% | Load test with the mock biller delay switch | Must |
| NFR-RES-3 | A biller timeout never loses money or status | When a biller does not answer within the configured timeout (10 s), 100% of such payments end in `Unknown` with funds still held; 0 automatic refunds from `Unknown` | Hard case 2 test, checked against the ledger | Must |
| NFR-RES-4 | Notification failure never affects payment result | With the SMS provider down, 100% of payments still reach `Completed`; failed messages are retried 3 times and then marked undelivered | Hard case 5 test | Must |
| NFR-RES-5 | A failing biller is cut off quickly | After 5 consecutive failures (configurable) a circuit breaker opens; calls to that biller then fail within 100 ms instead of waiting for the timeout, and new payments are refused before funds are held | Test with the mock biller set to fail | Should |

#### Modifiability

Brief target: *"Adding a biller touches only the Biller Integration module and configuration."*

| ID | Requirement | Metric and target | How it is measured | Priority |
|---|---|---|---|---|
| NFR-MOD-1 | Adding a new biller changes only Biller Integration and configuration | A new biller needs 0 modified Java files outside `com.paylink.billers`; allowed extra changes: one configuration entry and one catalog data row | `git diff --name-only` on the "add biller" pull request (hard case 8, discussion task) | Must |
| NFR-MOD-2 | ElectroCo API v2 is absorbed by its adapter only | All changed source files are under `billers/electroco`; 0 changed files in other modules; all tests of other modules pass unchanged | `git diff --stat` shown in the Phase 2 report | Must |
| NFR-MOD-3 | Business numbers are configuration, not code | Fees, limits, velocity values, timeouts and retry intervals are all editable without recompiling; a changed value is used by the next payment | Test that changes config and checks the result (FR-24) | Should |
| NFR-MOD-4 | Module boundaries are enforced | 0 violations of the rules "no module uses another module's repositories or internal packages" and "domain does not depend on Spring" | ArchUnit tests run in the CI pipeline; build fails on violation | Should |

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
| D-4 | US-2 (FR-2): who triggers the upgrade to Verified? An earlier draft had the customer being upgraded once "verification is approved"; the detailed story has an admin perform the upgrade. | An admin performs the upgrade (the approval check happens outside the system). The new 30,000 EGP limit applies to the next payment, and the change is written to the audit log with the old and new levels. An already-verified customer is rejected. |
| D-5 | US-5 (FR-5): should a balance change create "exactly one" or "at least one" ledger entry? One operation can touch several balances (for example a payment completion produces a charge, a fee and possibly an agent commission). | At least one ledger entry per operation, and every ledger entry has exactly one audit record (1:1 parity, NFR-A1). A rolled-back operation leaves no entries. |
| D-6 | US-6 (FR-6) vs US-15 (FR-15): when a biller is disabled, what happens to payments already in progress? One version says they continue; another says "any payment" is rejected. | Disabling affects new payments only: they are rejected with a "biller disabled/unavailable" reason and no funds are held. Payments already in progress continue to a final state so held funds are never stranded. Payment history is unchanged. |
| D-7 | US-11 (FR-11): `Failed` is used as an outcome state, but the final states are listed as Completed, Rejected and Refunded. Is `Failed` final? | `Failed` is not final. Once the hold is released the payment moves `Failed -> Refunded` (see D-1), which is final. `Completed`, `Rejected` and `Refunded` are final, and `Unknown` is not final. Any transition out of a final state is refused. |
| D-8 | NFR-P2 and NFR-P3: the brief only fixes the 100 payments/s target, not latency thresholds. | The p95 thresholds (500 ms for payments, biller time excluded; 1 s for ElectroCo inquiry) are team assumptions, chosen as realistic targets for the load test, and can be revised after Phase 2 measurements. |
| D-9 | FR-19 and FR-21: the velocity rule and a manual support block both reject payments with `ACCOUNT_BLOCKED`. Are they the same block? | Both use the same blocked state and reason, but a velocity block expires automatically after 10 minutes, while a support block lasts until support unblocks it. Support unblocking clears either kind immediately. |
| D-10 | FR-18 vs FR-6: global limits (5 to 10,000 EGP per payment) and each biller's own minimum and maximum amount can both apply. | Both apply and the stricter one wins. The global limit failure uses `AMOUNT_ABOVE_MAXIMUM` / `AMOUNT_BELOW_MINIMUM`; the biller-specific failure is reported with its own reason. Both values come from configuration or the catalog. |
| D-11 | FR-13: what happens when all three re-queries of an `Unknown` payment fail to establish the outcome? | The payment stays `Unknown` with the hold in place. It is not refunded automatically and is left to the daily reconciliation report (FR-26), where support reviews it. |
| D-12 | FR-18: what counts toward the "daily total", and which day boundary is used? | Payments in `FundsHeld`, `SentToBiller`, `Unknown` and `Completed` count; `Failed`, `Rejected` and `Refunded` do not. The day runs on Egypt local time (Africa/Cairo) and the boundary is configurable. |