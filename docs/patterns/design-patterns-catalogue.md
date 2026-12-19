# Design Patterns Catalogue and AI Refactoring Critique

The Student Brief requires **at least five patterns**, each documented with: the problem, code before, AI refactoring prompt and answer, critique of the answer, final code, and a mapping to repository folders.

The final source snapshot and the existing Phase 2 report identify the following five patterns. The source locations below are the reported/intended locations and must be checked against the final branch before submission.

## Pattern summary

| Pattern | Problem solved | Repository area / reported classes |
|---|---|---|
| Adapter | Hide biller-specific REST, XML, signed-v2 and async protocols behind one contract | `src/main/java/com/paylink/integration/`; `ElectroCoAdapter`, `ElectroCoV2Adapter`, `AquaCoAdapter`, `TopUpNetAdapter`, `RoutingBillerGatewayAdapter` |
| Factory | Select the correct biller adapter or fee strategy without scattering selection logic | `integration/` (`BillerAdapterFactory`); `fees/` (`FeeStrategyFactory`) |
| Strategy | Apply different fee formulas behind a common contract | `fees/` (`FeeStrategy`, `FixedFee`, `PercentageFee`, `TieredFee`) |
| Chain of Responsibility | Evaluate fraud rules in a configurable sequence | `fraud/` (`FraudRule`, `AccountBlockedRule`, `AmountLimitRule`, `DailyLimitRule`, `VelocityRule`) |
| Observer | Notify interested consumers of payment lifecycle changes without coupling payment orchestration to delivery channels | `notification/` (`PaymentEventObserver`, `NotificationDispatcher`) |

## 1. Adapter

**Problem.** ElectroCo uses REST/JSON, AquaCo uses XML/SOAP-like messages, and TopUpNet uses an asynchronous callback flow. ElectroCo v2 also changes field names, amount units and request signing. Payment logic should not know these wire formats.

**Before refactoring.** The report describes a common biller gateway/adapter contract. The original pre-refactor implementation was not included in the supplied evidence, so the team must attach the actual earlier code or commit link here; do not invent a before-code listing.

**AI refactoring prompt (template — replace with the exact prompt from the team's history).**  
“Refactor the biller-specific HTTP/XML request and response handling behind the existing `BillerAdapter`/`BillerGatewayPort` contract. Keep payment orchestration independent of protocol details. Preserve timeout, error mapping, idempotency and callback semantics. Show changed files and tests.”

**AI answer summary.** The reported implementation uses dedicated adapters and a routing gateway to translate between the common application contract and each biller's protocol.

**Critique.** A common adapter interface can hide important differences if it treats an asynchronous acceptance as final success. The implementation must preserve `ACCEPTED`/`UNKNOWN` distinctions, enforce timeouts, validate XML safely (including XXE protection), and avoid leaking biller DTOs into the payment domain.

**Final code.** `integration/` adapter implementations and routing gateway. Attach the final commit SHA and adapter contract test result.

## 2. Factory

**Problem.** Adapter and fee-strategy selection should be centralized rather than repeated as conditionals throughout application services.

**Before refactoring.** Attach the actual prior selection code or commit. It is not safe to reconstruct it from the final code.

**AI refactoring prompt (template).**  
“Introduce a small factory for selecting a configured `BillerAdapter` and `FeeStrategy`. Keep selection deterministic, reject unknown configuration clearly, and avoid reflection or a service locator unless required. Add tests for supported and unsupported keys.”

**AI answer summary.** The reported final design includes `BillerAdapterFactory` and `FeeStrategyFactory`.

**Critique.** A factory is useful only if it centralizes real construction/selection. If Spring configuration already injects a uniquely qualified adapter, an additional factory may duplicate responsibility. Verify that the factory is used and test unknown biller/strategy handling.

**Final code.** `integration/` (`BillerAdapterFactory`) and `fees/` (`FeeStrategyFactory`). Attach actual call sites and tests.

## 3. Strategy

**Problem.** Fixed, percentage-with-minimum, and tiered fees use different formulas. A common strategy contract allows a fee rule to be selected without embedding all formulas in payment orchestration.

**Before refactoring.** Attach the actual earlier conditional fee calculation from Git history.

**AI refactoring prompt (template).**  
“Refactor fee calculation into interchangeable strategies for fixed, percentage-with-minimum, and tiered fees. Use `BigDecimal`/the project's Money type, define rounding explicitly, and add boundary tests for minimums, tier thresholds, zero-fee promotions and currency.”

**AI answer summary.** The reported design uses `FeeStrategy` with concrete fixed, percentage and tiered implementations.

**Critique.** AI-generated financial calculations are risky if they use `double`, inconsistent rounding, or compare decimal values incorrectly. The team must verify scale, rounding mode, minimum fee, tier boundaries, promotion precedence and currency handling. Never accept a formula without boundary tests.

**Final code.** `fees/` strategy implementations and calculation use case. Attach tests and commit SHA.

## 4. Chain of Responsibility

**Problem.** Fraud checks include blocked-account, amount, daily-limit and velocity rules. A rule chain makes the checks independently testable and allows ordering to be explicit.

**Before refactoring.** Attach the actual earlier combined fraud conditional or the commit that preceded the chain.

**AI refactoring prompt (template).**  
“Refactor the fraud checks into a Chain of Responsibility with separate rules for blocked accounts, amount limits, daily totals and velocity. Preserve the order and rejection reasons. Avoid hidden side effects. Add tests for each rule and for short-circuit behaviour.”

**AI answer summary.** The reported design uses `FraudRule` and concrete rules such as `AccountBlockedRule`, `AmountLimitRule`, `DailyLimitRule` and `VelocityRule`.

**Critique.** Rule order can change outcomes; a chain that silently skips a rule or returns a generic rejection is unsafe. Ensure all required rules run in the intended order, reasons are auditable, and the fraud check occurs before funds are held.

**Final code.** `fraud/` rule implementations and chain/use-case classes. Attach tests for each rule and order.

## 5. Observer

**Problem.** Payment lifecycle changes should notify downstream consumers without making the payment module depend on SMS/email/push implementations.

**Before refactoring.** Attach the actual direct notification call or earlier code. Do not claim a before-state unless the commit exists.

**AI refactoring prompt (template).**  
“Decouple payment lifecycle handling from notification delivery using an observer/event contract. Keep notification failure from reversing a completed payment. Add bounded retries, idempotency and tests for provider failure.”

**AI answer summary.** The reported design uses `PaymentEventObserver` and `NotificationDispatcher` to separate event observation from delivery.

**Critique.** An in-process observer is not a durable message broker. A listener can be lost on process crash, and retry state is not durable unless persisted. Do not claim broker-backed delivery unless the Docker Compose/runtime actually runs a broker or equivalent service split. Ensure retries are bounded and duplicate events do not send duplicate notifications.

**Final code.** `notification/` observer/dispatcher and payment event publisher. Attach integration test and runtime evidence.

## Evidence completion checklist

- [ ] Replace each prompt template with the exact prompt from the team's real AI history.
- [ ] Link the actual before-code commit for each pattern.
- [ ] Link the final implementation commit.
- [ ] Confirm each named class exists and is used in the final source.
- [ ] Attach passing tests for each pattern.
- [ ] Record at least one concrete AI mistake/risk and how the team corrected it for each pattern.

**Honesty note:** This catalogue identifies the patterns and provides the required critique structure. It does not fabricate historical before-code, verbatim prompts, AI answers, or test results that were not present in the supplied materials.
