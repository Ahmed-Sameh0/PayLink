# Change Record: ElectroCo API v2

## Change request

ElectroCo API v2 changes the request/response field names, expresses monetary amounts in piasters rather than EGP, and requires signed requests. The project requirement is to absorb this change inside the integration boundary without modifying payment or other business modules.

## Intended implementation

The Phase 2 report identifies these implementation elements:
- `ElectroCoV2Adapter` — maps the v2 request/response contract and converts EGP amounts to/from piasters.
- `ElectroCoV2Signer` — signs outgoing requests using HMAC-SHA256 and the configured signing secret.
- `BillerIntegrationConfig` — selects v1 or v2 using `paylink.billers.electroco.api-version`.
- `ElectroCoV2AdapterTest` — verifies mapping, amount conversion and signing.

## Change boundary

Expected changed files (verify against the actual final Git diff):
1. `src/main/java/com/paylink/integration/.../ElectroCoV2Adapter.java`
2. `src/main/java/com/paylink/integration/.../ElectroCoV2Signer.java`
3. `src/main/java/com/paylink/integration/.../BillerIntegrationConfig.java`
4. `src/test/java/com/paylink/integration/.../ElectroCoV2AdapterTest.java`

The exact package subdirectories must be copied from the repository. The list above is a logical file list; do not submit it as an exact path inventory until verified with `git diff --name-status <phase1-tag>..<phase2-tag>`.

## Isolation claim

The intended claim is that payment, accounts, catalog, fees, fraud, notification and reconciliation do not need changes for the ElectroCo v2 protocol update because they depend on the biller gateway/adapter contract.

This claim is only proven by a Git diff between the Phase 1 baseline and final Phase 2 commit. Attach:
- `git diff --name-status <phase1-tag>..<phase2-tag>`
- the final commit SHA/tag
- passing `ElectroCoV2AdapterTest`
- a payment-flow integration test using the v2 configuration
- evidence that v1 remains selectable if backward compatibility is required

## Risks and validation

- Decimal-to-piaster conversion must avoid floating-point arithmetic and define rounding/rejection behaviour.
- HMAC signing must use the exact canonical payload/encoding required by the mock contract.
- Secrets must come from environment/configuration, not be committed.
- Tests should cover invalid signature, renamed fields, amount conversion, and error mapping.
- Do not claim “only integration files changed” until the Git diff confirms it.
