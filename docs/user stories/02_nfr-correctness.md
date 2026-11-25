## Non-Functional Requirement: Correctness

Author: Adham

**Priority:** Must

**Requirement:** The system must maintain financial correctness under duplicate submissions and concurrent payment requests.

**Measurable Target:** Zero double charges and zero negative balances in the concurrency and duplicate tests.

| Aspect | Acceptance / Measurement |
|---|---|
| Duplicate requests | When the same logical payment request is submitted repeatedly with the same idempotency key, exactly one payment and one charge are created; subsequent requests return the original result. |
| Concurrent payments | When concurrent payment requests compete for wallet funds that are sufficient for only one request, no more than one request succeeds; the other request(s) are rejected and the wallet never has a negative available balance. |
| Wallet and ledger consistency | Payment processing preserves consistency between wallet available/held funds and the corresponding ledger records; balances are derived from ledger entries rather than being overwritten independently. |

**Verification:** Run automated duplicate-request and concurrent-payment tests. The tests must demonstrate zero duplicate charges and zero negative wallet balances.
