# Accounts & Wallet module (Person A)

Package: `com.paylink.accounts` (domain / application / infrastructure / presentation, same layering as `payment`).
Shared audit contract: `com.paylink.shared.audit`.

## What it covers
US-1 register (+ login), US-2 upgrade to verified, US-3 balance and history, US-4 top-up (simulated card, agent cash),
US-5 ledger for every balance change, US-12 / FR-12 hold-release-capture, FR-17 agent commission credit,
FR-27 refund credit (compensating entry), US-21 block/unblock (+ velocity-block entry point), FR-25 audit of money movements.

## The contract other modules call
| Who | Call | Behaviour |
|---|---|---|
| B (Payment) | `WalletService.holdFunds(customerId, paymentRef, total)` | `HELD` or `INSUFFICIENT_FUNDS` (-> mark payment Rejected). Safe to repeat for the same ref. |
| B | `WalletService.captureFunds(paymentRef, total)` | call when payment becomes COMPLETED. `true` also if already captured. |
| B | `WalletPort.releaseFunds` / `creditRefund` | already implemented by `PaymentWalletAdapter` (bean `paymentWalletPort`). |
| B | `WalletService.creditCommission(agentId, paymentRef, amount)` | call on COMPLETED with an agent. Once per payment. |
| C (Fraud) | `AccountQueries.verificationLevelOf(id)`, `isBlocked(id)` | BASIC/VERIFIED for the daily limit; block status. |
| C (Fraud) | `AccountAdministration.blockForVelocity(id, Duration.ofMinutes(10), reason)` | 5-in-60s rule. |

Rules enforced inside the wallet: one hold per payment reference (also a DB unique constraint), a hold is settled exactly once,
a payment is refundable only after capture and never beyond its total, a refund request is credited once, every ledger entry gets one audit record.

## REST endpoints (11)
`POST /api/accounts/customers`, `POST /api/accounts/agents` (admin), `POST /api/accounts/login`, `GET /api/accounts/{id}`,
`POST /api/accounts/{id}/verify` (admin), `POST /api/accounts/{id}/block|unblock` (support/admin),
`GET /api/wallets/{ownerId}`, `GET /api/wallets/{ownerId}/history?limit&offset`,
`POST /api/wallets/{ownerId}/top-ups/card`, `POST /api/wallets/{ownerId}/top-ups/cash` (agent).
The caller is identified by header `X-Account-Id` (placeholder until real login tokens exist); each use case still checks the role.

## Where this differs from the diagrams (decided so code works now; update diagrams later)
1. `users.is_blocked/blocked_until` -> table `account_blocks` (class diagram `AccountBlock`: source, reason, history).
2. New tables from the class diagram: `funds_holds`, `wallet_top_ups`, `account_blocks`.
3. Ledger stores a positive `amount` plus `direction` (class diagram); the signed value is derived (`ERD` / refund sequence).
4. `ledger_entries` links to payments by `payment_reference` (string), because `payments` is keyed by `reference`, not a UUID.
5. `audit_logs.actor_id` is a string (SYSTEM actions have none); ledger and audit tables have an immutability trigger.
6. SQL Server types are used (`UNIQUEIDENTIFIER`, `VARCHAR`), not `JSONB`. Decision: SQL Server, as in the architecture diagram and docker-compose.

## Not done here / open items for the team
- No fee-income or biller-clearing system wallet: capture only debits the customer's HELD bucket.
- Refund approval by support is audited as SYSTEM at ledger level; the approver's own audit record belongs in B's `ApproveRefund`.
- Login returns the account only (no JWT); top-up requests have no idempotency key.
- B's use cases still have no Spring beans / adapters (`RefundRequestRepository`, `TopUpNetCallbackRepository`, `BillerGatewayPort`), so the full application context cannot start until B adds them.

## Tests and how to run
`mvn test` runs everything. `./run-tests.sh` runs the Spring-free layers with only JUnit (used while developing).
TDD evidence: `git log --oneline` shows `test(red)` commits followed by `feat(green)` commits for each feature.
