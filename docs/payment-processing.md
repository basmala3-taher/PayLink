# Person 2 — Payment Processing

## Scope
Payment initiation, lifecycle/state transitions, idempotency, wallet/biller/fee orchestration,
daily and single-payment limits, velocity blocking, Unknown state, persisted retries, callback
handling, payment lookup, and payment status history.

## Package
`paylink/src/main/java/com/paylink/payment/`

- `api/`: REST request/callback DTOs and controller.
- `application/`: use case/orchestration and Spring configuration.
- `application/port/out/`: Wallet, Biller, Fee, persistence, event, risk and history contracts.
- `domain/`: Payment aggregate and statuses.
- `state/`: authoritative state transition guard, implemented with the State pattern (`PaymentState`, `PaymentStates`).
- `fraud/`: single-payment/daily limits and velocity rules, linked as a Chain of Responsibility (`FraudCheckChain`).
- `idempotency/`: idempotency record and fingerprint behavior.
- `retry/`: retry policy, persistence port and scheduled worker.
- `infrastructure/persistence/`: JPA entities and SQL adapters.

## REST API
- `POST /api/v1/payments` — requires `Idempotency-Key`; initiates a payment.
- `GET /api/v1/payments/{reference}` — retrieves current payment status.
- `GET /api/v1/payments/{reference}/history` — returns persisted state transitions in chronological order.
- `POST /api/v1/payments/{reference}/callback` — internal callback entry point.

The callback endpoint MUST be protected by biller signature/authentication at the gateway
or integration adapter before production exposure. Do not expose it as an unauthenticated
public endpoint.

## Contracts consumed
`WalletPort`, `BillerPaymentPort`, `FeeQuotePort`, and `PaymentEventPublisher` are ports.
Person 1 supplies the wallet adapter; Person 3 supplies biller and fee adapters; Person 4
supplies the event-bus integration. This module must not depend on their repositories.

## Rules
- Money is `BigDecimal`; SQL Server uses `DECIMAL(18,2)`.
- Amount range: 5.00–10,000.00 EGP.
- Daily limits: Basic 5,000.00 EGP; Verified 30,000.00 EGP.
- Velocity: the sixth request inside 60 seconds blocks for 10 minutes.
- Biller live timeout: 10 seconds (`paylink.payment.biller-timeout`). `PaymentService` now
  enforces it itself for `submit` and `inquire`: on timeout, error or interruption the result is
  `UNKNOWN` and the funds stay held. The adapter should still use its own HTTP timeout.
- Unknown inquiry retries: 1, 5 and 15 minutes; after the third attempt the payment remains
  Unknown for reconciliation. Never release a hold while the biller outcome is uncertain.
- Allowed states: Initiated -> FundsHeld/Rejected; FundsHeld -> SentToBiller;
  SentToBiller -> Completed/Failed/Unknown; Unknown -> Completed/Failed;
  Failed -> Refunded after hold release. Completed, Rejected and Refunded are final.

## Database
V1 already defines Payment, FraudCheck and IdempotencyRecord. V2 adds BillerReference,
BlockedUntil, scoped idempotency columns, PaymentStatusHistory and RetrySchedule.
Person 2 adds V3 (`HoldReference`) so the same wallet hold can be confirmed/released after
an asynchronous callback or retry. Do not edit V1 or V2.

## Local build
Run from `paylink/`: `mvn clean verify`.

## Integration blockers / review notes
- Wallet/Biller/Fee/Event adapters are external team contracts and must be provided before
  the whole Spring application can start.
- Biller adapter must enforce the configured 10-second timeout and return a stable biller
  reference for later inquiry.
- Callback authentication/signature verification is intentionally delegated to the biller
  integration/security layer.
- Idempotency uniqueness is enforced by the SQL unique index. The initiation flow still
  needs a concurrency integration test against SQL Server to verify two simultaneous
  first-time requests with the same key cannot both reach the biller. A database-level
  reservation/claim operation should be agreed before production sign-off.
- Retry polling is scheduled locally. The current due-retry query is not a distributed claim/lease; run a single scheduler instance until a database claim/lease is implemented and tested.
- Payment history is exposed for support lookup, but role-based authorization must be enforced by the shared security layer before production use.

## Payment API details

### Initiate payment
`POST /api/v1/payments`

Headers: `Idempotency-Key: <unique-client-key>`

The JSON body is represented by `InitiatePaymentRequest` and includes the customer, service,
biller/service codes, channel, amount and verification level. The amount must be sent as a
JSON decimal (not a floating-point calculation in application code).

Expected outcomes:
- `202 Accepted`: payment accepted for processing; inspect the returned `reference` and `status`.
- `400 Bad Request`: invalid request or configured payment limit violation.
- `409 Conflict`: same idempotency key reused with different request data, or request conflicts
  with an existing in-progress operation.

### Get current status
`GET /api/v1/payments/{reference}`

Returns the persisted payment reference, status, amount, fee and total amount. Returns `404`
when the reference does not exist.

### Get status history
`GET /api/v1/payments/{reference}/history`

Returns an ordered array of status-history entries containing `historyId`, `previousStatus`,
`newStatus`, `changedAt` and `reason`. Returns `404` when the payment reference does not exist.
The endpoint is intended for the support workflow; enforce support-role authorization in the
shared security layer before exposing it outside a trusted environment.

### Biller callback
`POST /api/v1/payments/{reference}/callback`

Internal integration endpoint. The callback payload is mapped by `BillerCallbackRequest`.
The integration layer must authenticate/signature-check the biller before forwarding the
callback. Repeated callbacks after a terminal state return the current result and do not repeat
wallet confirmation/release.

## Unit-test coverage

The payment application tests cover initiation lifecycle outcomes, idempotency replay and
request-fingerprint conflicts, callback success/failure and duplicate terminal callbacks,
retry success/failure/unknown outcomes, retry exhaustion, missing biller references, stale
retry records, state transitions, limits and velocity rules. These are unit tests using mocked
ports; they do not replace SQL Server, multi-instance or external-adapter integration tests.

