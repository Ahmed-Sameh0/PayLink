# Non-Functional Requirements: Resilience and Modifiability (Person C)

Each requirement is measurable and says how it will be checked. Targets are validated in Phase 2 with automated tests or reports.

## Resilience

Brief target: *"A biller outage does not stop payments to other billers."*

| ID | Requirement | Metric and target | How it is measured | Priority |
|---|---|---|---|---|
| NFR-RES-1 | A biller outage must not affect payments to other billers | With ElectroCo returning errors for 100% of calls for 5 minutes, at least 99% of AquaCo and TopUpNet payments in the same period still complete normally | Automated test: stop/fail the ElectroCo mock, run payments to the other two, count successes | Must |
| NFR-RES-2 | A slow biller must not block threads of other billers | Each biller has its own bulkhead (thread/concurrency limit, default 20). With AquaCo delayed 4 s under load, ElectroCo p95 response time rises by less than 20% | Load test with the mock biller delay switch | Must |
| NFR-RES-3 | A biller timeout never loses money or status | When a biller does not answer within the configured timeout (10 s), 100% of such payments end in `Unknown` with funds still held; 0 automatic refunds from `Unknown` | Hard case 2 test, checked against the ledger | Must |
| NFR-RES-4 | Notification failure never affects payment result | With the SMS provider down, 100% of payments still reach `Completed`; failed messages are retried 3 times and then marked undelivered | Hard case 5 test | Must |
| NFR-RES-5 | A failing biller is cut off quickly | After 5 consecutive failures (configurable) a circuit breaker opens; calls to that biller then fail within 100 ms instead of waiting for the timeout, and new payments are refused before funds are held | Test with the mock biller set to fail | Should |

## Modifiability

Brief target: *"Adding a biller touches only the Biller Integration module and configuration."*

| ID | Requirement | Metric and target | How it is measured | Priority |
|---|---|---|---|---|
| NFR-MOD-1 | Adding a new biller changes only Biller Integration and configuration | A new biller needs 0 modified Java files outside `com.paylink.billers`; allowed extra changes: one configuration entry and one catalog data row | `git diff --name-only` on the "add biller" pull request (hard case 8, discussion task) | Must |
| NFR-MOD-2 | ElectroCo API v2 is absorbed by its adapter only | All changed source files are under `billers/electroco`; 0 changed files in other modules; all tests of other modules pass unchanged | `git diff --stat` shown in the Phase 2 report | Must |
| NFR-MOD-3 | Business numbers are configuration, not code | Fees, limits, velocity values, timeouts and retry intervals are all editable without recompiling; a changed value is used by the next payment | Test that changes config and checks the result (FR-24) | Should |
| NFR-MOD-4 | Module boundaries are enforced | 0 violations of the rules "no module uses another module's repositories or internal packages" and "domain does not depend on Spring" | ArchUnit tests run in the CI pipeline; build fails on violation | Should |
