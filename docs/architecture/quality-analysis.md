# Architecture Quality Analysis

## Selected style and evolution

The core Accounts, Wallet, Biller Catalog, Payment Processing, Biller Integration and Fees modules remain a layered modular monolith. This keeps money-related workflows close to one database transaction boundary and avoids unnecessary synchronous network hops. Notifications and Reconciliation now consume terminal payment events from separate durable RabbitMQ queues, while retaining module-owned persistence and interfaces.

## Performance

- In-process calls are used for synchronous checks and payment orchestration; RabbitMQ is used for terminal side effects.
- Provider calls have a configured timeout and Unknown state; the retry scheduler handles later inquiry.
- SQL Server indexes and bounded notification retries reduce avoidable work.
- The assignment target is 100 payments/second for one minute. It is a target, not a measured result in this archive. Run a load test against the complete Compose stack and attach the measured throughput and latency before claiming it.

- `loadtest/payments.js` (k6) is the load test for this target; see `docs/load-test.md` for how to run it and where to record the measured numbers.

## Correctness

- Wallet debit, PayLink fee income and agent commission are written in one database transaction (`WalletPortAdapter.confirmHold` -> `CommissionService.settleCompletedPayment`), so they cannot get out of step. Each is idempotent per payment.
- Callbacks, retries and reconciliation for one payment are serialised in `PaymentService.handleBillerCallback`, so a duplicate callback is ignored (hard case 6). The lock is per process; with several application instances the next step would be a database row lock on the payment.

## Availability

- One biller adapter failure is mapped to that provider's outcome and should not disable other adapters.
- Notification and reconciliation consumers are separated from the payment request path by durable queues. Consumer failures are dead-lettered rather than endlessly requeued.
- Payment events are published directly after status changes; no transactional outbox/publisher-confirm recovery is implemented. A process crash between database commit and publish remains a known event-loss window.
- SQL Server and RabbitMQ are single Compose instances. This is suitable for a local assignment demonstration, not production high availability.

## Modifiability

- ElectroCo v2 field changes, piaster conversion and HMAC signing are isolated in `ElectroCoV2Adapter`; PaymentService continues to use the same payment port.
- Fee algorithms are Strategy implementations; fee and payment-limit values are loaded from `SystemSetting` at runtime and can be changed through the settings API.
- New biller payment adapters register through `BillerAdapter` and `BillerPaymentRouter`. Bill inquiry is implemented for ElectroCo/AquaCo; TopUpNet is prepaid and therefore uses a supplied top-up amount rather than a due-bill inquiry.

## Evidence required before submission

Attach the actual `mvn clean verify` output and JaCoCo report, all eight hard-case test results, Compose health checks including RabbitMQ consumers, a 100-payments/second load-test result, and the ElectroCo v2 integration test. Do not describe these targets as measured until the team has run them.
