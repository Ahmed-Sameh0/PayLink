# User Stories FR-15 to FR-21 (Person C)

Format: Given / When / Then. Priorities follow the brief (Must / Should / Could).
Related hard cases refer to section 2.7 of the brief.

---

## US-15 - Support billers with different formats (FR-15) - Must

**As a** customer, **I want** to pay electricity, water and mobile top-up bills from one wallet, **so that** I do not need a different app for each company.

**Module:** Biller Integration

**Acceptance criteria**

1. *Given* ElectroCo is active and the meter number is valid, *when* the customer runs a bill inquiry, *then* the system calls ElectroCo through its REST/JSON adapter and returns the amount due.
2. *Given* AquaCo is active, *when* a payment is sent, *then* it goes out as SOAP-style XML and AquaCo's error codes are mapped to PayLink failure reasons.
3. *Given* TopUpNet answers "accepted", *when* no callback has arrived yet, *then* the payment stays `SentToBiller` until the callback says success or failed.
4. *Given* a biller is disabled in the catalog, *when* a customer tries to pay it, *then* the payment is refused with a clear "biller unavailable" reason and no money is held.
5. *Given* a new biller adapter is added, *when* the application starts, *then* existing billers keep working unchanged.

**Related:** hard cases 2, 3, 6, 8. NetCo batch is optional (Could) and not required for this story.

---

## US-16 - Fees follow the business rules (FR-16) - Must

**As a** customer, **I want** to see the exact fee before I pay, **so that** I am not surprised by the total.

**Module:** Fees & Commissions

**Acceptance criteria**

1. *Given* an electricity or water bill of any amount, *when* the fee is calculated, *then* the fee is 2.50 EGP.
2. *Given* a mobile top-up of 100.00 EGP, *when* the fee is calculated, *then* the fee is 1.50 EGP (1.5%); *given* a top-up of 50.00 EGP, *then* the fee is 1.00 EGP (minimum).
3. *Given* an internet bill of 200.00 EGP, *when* the fee is calculated, *then* the fee is 2.00 EGP; *given* 200.01 EGP, *then* the fee is 4.00 EGP.
4. *Given* a promotion period is configured for one biller with start and end dates, *when* a payment to that biller is made inside the period, *then* the fee is 0; *when* it is made outside the period or to another biller, *then* the normal fee applies.
5. *Given* any fee calculation, *when* the result is stored, *then* it is an exact decimal rounded HALF_UP to 2 places, never a floating-point value.
6. *Given* fee values are changed in configuration, *when* the next payment is calculated, *then* the new values are used without changing code.

**Related:** FR-24, FR-8.

---

## US-17 - Agent pays on behalf of a customer (FR-17) - Should

**As an** agent at a PayLink terminal, **I want** to pay a bill for a customer and earn a commission, **so that** I am paid for serving people who come to my shop.

**Module:** Payment Processing, Fees & Commissions

**Acceptance criteria**

1. *Given* an agent is logged in at a terminal and a customer asks to pay a bill, *when* the agent submits the payment for that customer, *then* the payment is recorded with both the customer and the agent.
2. *Given* the payment has an agent and a fee of 2.50 EGP, *when* the payment becomes `Completed`, *then* 1.00 EGP (40% of the fee) is credited to the agent's wallet as a ledger entry.
3. *Given* the payment becomes `Failed`, `Rejected` or `Refunded`, *then* no commission is credited.
4. *Given* a promotion makes the fee 0, *when* the payment completes, *then* the commission is 0.
5. *Given* the commission percentage is changed in configuration, *when* the next payment completes, *then* the new percentage is used.

**Related:** FR-4 (agent cash), FR-25 (audit).

---

## US-18 - Reject payments above the limits (FR-18) - Must

**As a** compliance officer, **I want** payments above the allowed limits to be rejected with a clear reason, **so that** PayLink stays within its risk rules.

**Module:** Fraud Checks

**Acceptance criteria**

1. *Given* a single payment above 10,000 EGP, *when* it is submitted, *then* it becomes `Rejected` with reason `AMOUNT_ABOVE_MAXIMUM`; *given* an amount below 5 EGP, *then* it becomes `Rejected` with reason `AMOUNT_BELOW_MINIMUM`.
2. *Given* a basic account that has already paid 4,800 EGP today, *when* it submits a 300 EGP payment, *then* the payment is `Rejected` with reason `DAILY_LIMIT_EXCEEDED`.
3. *Given* a basic account that has paid 4,700 EGP today, *when* it submits a 300 EGP payment (total exactly 5,000), *then* the payment is allowed.
4. *Given* a verified account, *when* its daily total would pass 30,000 EGP, *then* the payment is `Rejected` with `DAILY_LIMIT_EXCEEDED`.
5. *Given* a payment is rejected by a limit, *then* no funds are held and the customer sees the reason.
6. *Given* limit values are edited in configuration, *then* the next payment uses them without a redeploy.

**Related:** FR-2, FR-24.

---

## US-19 - Velocity rule blocks rapid payments (FR-19) - Should

**As a** security analyst, **I want** an account that makes too many payments too fast to be blocked for a while, **so that** stolen credentials cannot drain a wallet quickly.

**Module:** Fraud Checks

**Acceptance criteria**

1. *Given* an account made 5 payments in the last 60 seconds, *when* it submits a 6th, *then* the 6th is `Rejected` and the account is blocked for 10 minutes.
2. *Given* an account is blocked by the velocity rule, *when* it submits any payment during those 10 minutes, *then* the payment is `Rejected` with reason `ACCOUNT_BLOCKED`.
3. *Given* 10 minutes have passed, *when* the account submits a payment, *then* the payment is evaluated normally.
4. *Given* a payment request is a repeat with the same idempotency key, *when* it is received, *then* it does not count again toward the velocity limit.
5. *Given* the window (60 s), count (5) and block time (10 min) are in configuration, *then* changing them needs no code change.

**Related:** hard case 1, FR-10.

---

## US-20 - Support searches a payment by reference (FR-20) - Must

**As a** support employee, **I want** to search a payment by its reference and see its full history, **so that** I can answer customer complaints quickly.

**Module:** Payment Processing

**Acceptance criteria**

1. *Given* a payment reference that exists, *when* support searches it, *then* the system returns the payment details: customer, biller, amount, fee, total, current state and biller reference.
2. *Given* the same payment, *then* the result also shows every state change in order with time and reason (for example Initiated, FundsHeld, SentToBiller, Unknown, Completed).
3. *Given* a reference that does not exist, *when* support searches it, *then* the system answers "not found" without an error page.
4. *Given* a user who is not support or admin, *when* they call the search, *then* access is denied.
5. *Given* a payment is in `Unknown`, *then* the history shows that and the number of re-query attempts made.

**Related:** FR-11, FR-13, FR-25.

---

## US-21 - Support blocks and unblocks an account (FR-21) - Should

**As a** support employee, **I want** to block and unblock a customer account, **so that** I can stop suspicious activity and restore normal service.

**Module:** Accounts & Wallet

**Acceptance criteria**

1. *Given* an active account, *when* support blocks it with a reason, *then* the account is marked blocked and the action is written to the audit log with who, when and why.
2. *Given* a blocked account, *when* it submits a payment, *then* the payment is `Rejected` with reason `ACCOUNT_BLOCKED`.
3. *Given* a blocked account, *when* support unblocks it, *then* the account can pay again immediately, including when the block came from the velocity rule.
4. *Given* a blocked account, *then* the customer can still view their balance and history.
5. *Given* a user who is not support or admin, *when* they try to block or unblock, *then* access is denied.

**Related:** FR-19, FR-25.
