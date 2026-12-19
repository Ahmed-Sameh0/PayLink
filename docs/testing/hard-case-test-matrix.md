# Hard-Case Test Matrix

The Student Brief requires one automated test for each of the eight hard cases in Section 2.7. This matrix is a traceability aid. A test class name alone is not proof: inspect the assertion, run it, and record the final CI result.

| # | Required hard case | Required safe behaviour | Candidate source/test area to inspect | Evidence to record |
|---|---|---|---|---|
| 1 | Duplicate payment request / same idempotency key | Same key and same payload must not charge twice; conflicting payload must be rejected | `payment/`; `InitiatePaymentTest` and payment controller tests | Test method, assertion, DB uniqueness constraint, CI result |
| 2 | Biller timeout (e.g. 12 seconds) | Mark outcome `UNKNOWN`; keep funds held; do not automatically refund | `payment/`, `integration/`; payment orchestration and biller adapter tests | Assert status is UNKNOWN and held balance remains |
| 3 | AquaCo failure/refusal | Release the hold only when biller refusal establishes payment did not occur | `integration/`, `payment/`; AquaCo adapter and failure-flow tests | Assert failure status and hold release/ledger entries |
| 4 | Concurrent wallet payments | Atomic/serialized wallet operation prevents negative available balance or double spend | `accounts/`; wallet service/repository concurrency tests | Run concurrent requests against real SQL Server; assert non-negative balance and consistent ledger |
| 5 | Notification provider unavailable | Payment remains completed; notification retries are bounded and do not reverse payment | `notification/`; dispatcher/retry tests | Assert payment state unchanged and retry count/terminal result |
| 6 | Duplicate TopUpNet callback | Duplicate callback/event ID is idempotently ignored; no duplicate capture/refund | `integration/`, `payment/`; `ReceiveTopUpNetCallbackTest` | Assert one state transition and one financial ledger effect |
| 7 | Settlement mismatch | Reconciliation reports missing/extra/amount mismatch; does not silently mutate financial history | `reconciliation/`; `ReconcileSettlementTest` | Assert discrepancy classification and report output |
| 8 | Add a new biller without changing payment logic | New adapter/configuration can be added behind the existing port; payment module remains unchanged | `integration/`, `payment/`; adapter contract/routing tests | Git diff showing integration-only change plus contract test |

## Result recording template

For each row, add:
- **Test class and method:** exact fully qualified test name.
- **Assertion:** what the test verifies.
- **Execution:** CI workflow URL and commit SHA.
- **Result:** PASS/FAIL/SKIPPED.
- **Gap:** any missing integration/database assertion.

## Important distinction

A unit test using mocks may prove domain behaviour but not SQL Server transaction isolation, migration correctness, or end-to-end Docker integration. For cases involving concurrent balances, callback uniqueness, and settlement persistence, include integration tests against the real database/container where required.

Do not mark all eight cases as passing until each has an automated assertion and a green run on the final commit.
