# Mock billers

Three fake billers in one small Java program (JDK only, no libraries).
They follow the contracts in `docs/biller-contracts.md` and can be told to fail on purpose.

| Biller | Port | Protocol | Default behaviour |
|---|---|---|---|
| ElectroCo | 9001 | REST / JSON | fast, bill = 350.00 EGP for any meter of 6-12 digits |
| AquaCo | 9002 | XML over HTTP | 2-4 s delay, bill = 200.00 EGP, rejects amount above the bill (code 102) |
| TopUpNet | 9003 | REST / JSON, async | answers `202 ACCEPTED`, calls back after 3 s |

## Run

```bash
docker compose --profile billers up --build mock-billers
# or without Docker:
javac -d out src/mock/*.java && java -cp out mock.MockBillers
```

Environment variables (optional): `ELECTROCO_PORT`, `AQUACO_PORT`, `TOPUPNET_PORT`,
`AQUACO_MIN_DELAY_MS`, `AQUACO_MAX_DELAY_MS`, `TOPUPNET_CALLBACK_DELAY_MS`,
`TOPUPNET_CALLBACK_SECRET`.

## Make a biller fail (failure injection)

Every biller has `POST /admin/behavior?mode=<MODE>&delayMs=<ms>` and `POST /admin/reset`.

| Mode | Effect | Hard case |
|---|---|---|
| `SLOW` + `delayMs=12000` | records the payment, answers late | 2 (ElectroCo timeout -> Unknown) |
| `REFUSE` | biller refuses the payment | 3 (AquaCo error code -> Failed) |
| `ERROR` | HTTP 500 / system error, nothing recorded | resilience |
| `DUPLICATE_CALLBACK` | TopUpNet sends each callback twice, same `eventId` | 6 |
| `CALLBACK_FAILED` | TopUpNet final result is `FAILED` | refund flow |
| `NO_CALLBACK` | TopUpNet never calls back | Unknown + re-query |

```bash
curl -X POST "localhost:9001/admin/behavior?mode=SLOW&delayMs=12000"
curl -X POST "localhost:9001/admin/reset"
```

## Try them by hand

```bash
curl localhost:9001/api/v1/bills/12345678
curl -X POST localhost:9001/api/v1/payments -d '{"paymentReference":"R1","meterNumber":"12345678","amount":350.00}'
curl -X POST localhost:9002/aquaco/inquiry -d '<InquiryRequest><AccountNo>5551234</AccountNo></InquiryRequest>'
curl -X POST localhost:9003/api/topups -d '{"paymentReference":"T1","phoneNumber":"01012345678","amount":50,"callbackUrl":"http://localhost:8080/api/callbacks/topupnet"}'
```

A repeated payment reference returns the first result (the billers de-duplicate), so
retries are safe.

Set the same `PAYLINK_TOPUPNET_CALLBACK_SECRET` for the application and
`TOPUPNET_CALLBACK_SECRET` for the mock billers. TopUpNet sends its configured secret
with callbacks, and the application rejects callbacks without the matching
`X-TopUpNet-Callback-Secret` header. Configure the shared secret out of band; it is
not sent to the biller in the payment request.
