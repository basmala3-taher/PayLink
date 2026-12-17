# PayLink

Java 21 / Spring Boot backend for wallet-based bill payments. The repository includes the Phase 1 requirements and design pack and the Phase 2 implementation, tests, integrations and deployment files.

## Run locally

```bash
cp .env.example .env
```

```bash
docker compose up -d --build
```

Health check: `http://localhost:8080/actuator/health`.

Requires Docker Desktop. Set `DB_PASSWORD` and `RABBITMQ_PASSWORD` in `.env` to strong local secrets before starting the stack.

## Modules

- `accounts` — customer registration and verification.
- `wallet` — ledger-derived balances, customer/agent wallet holds, top-ups and confirmed-failure releases.
- `billercatalog` — biller and service catalogue.
- `payment` — payment lifecycle, idempotency, persisted account-level fraud checks and retries.
- `billerintegration` — ElectroCo REST (v1/v2), AquaCo XML and TopUpNet callback adapters.
- `fees` — fixed, percentage and tiered fees, promotions, PayLink fee income and agent commission (both written in the same transaction that confirms the wallet hold).
- `notifications` — SMS, push and email notification dispatch with retries; Docker Compose enables durable RabbitMQ event delivery.
- `reconciliation` — settlement CSV import, two-way discrepancy reporting, resolution of Unknown payments from the settlement file and an idempotent payment-event inbox.
- `settings` — database-backed fee/limit settings editable at runtime through the admin API.

## Bill inquiry and runtime settings

- `POST /api/bill-inquiries` returns the bill amount, service fee and total before payment. AquaCo and ElectroCo support bill inquiry; TopUpNet is prepaid and accepts a customer-supplied top-up amount instead.
- `GET /api/admin/settings?key=fee.utility-fixed` reads an allowed setting. `PUT /api/admin/settings/{key}` updates it; the request body is `{ "value": "3.00", "performedBy": "admin" }`. Restrict this admin endpoint to a trusted network/API gateway in a deployed environment. Every update is written to `AuditLog`.

## ElectroCo API v2 change request

The default local stack uses ElectroCo v1. To run the Phase 2 change request, set `ELECTROCO_API_VERSION=2` in `.env`, keep `ELECTROCO_SIGNING_SECRET` identical for the app and mock, then rebuild with `docker compose up -d --build`. The v2 adapter signs requests and converts EGP amounts to piasters without changing Payment Processing.

## Access control (staff and callback secrets)

Docker Compose sets two shared secrets (change them in `.env`):

- `STAFF_API_KEY` (default `local-staff-key`): send it as header `X-Api-Key` on admin settings, reconciliation, biller catalogue changes, account block/verify and payment history.
- `CALLBACK_SECRET` (default `local-callback-secret`): send it as header `X-Callback-Secret` on `POST /api/v1/payments/{reference}/callback`. The TopUpNet mock sends it automatically.

If a secret is blank the matching rule is off (unit tests, first local run). This protects staff and callback routes only; customer endpoints still trust the caller and need a gateway or real login in production.

Example: `curl -H "X-Api-Key: local-staff-key" "http://localhost:8080/api/admin/settings?key=fee.utility-fixed"`

## Reconciliation

`POST /api/reconciliation/settlements` (multipart: `billerCode`, `reportDate`, `file`; CSV `reference,amount,status`). It compares both ways: rows the biller lists against PayLink, and Completed/Unknown payments of that day that the biller did not list. A payment that is Unknown is resolved from the file (paid -> Completed, refused -> Failed and the hold is released); an Unknown payment missing from the file becomes Failed only after a 30-minute grace period. Everything else is written to `ReconciliationDiscrepancy`.

## Tests

- `mvn -f paylink/pom.xml clean verify` runs all unit tests and the 70% domain coverage check.
- `SqlServerWalletIntegrationTest` runs the real wallet SQL on SQL Server (concurrent holds, fee income). See the class comment for the command; CI runs it in the `integration-sqlserver` job.
- Load test (100 payments/s for 60 s): `loadtest/payments.js`, see `docs/load-test.md`.

## API

OpenAPI specification: `docs/openapi/paylink-api.yaml`.

## Assignment documentation

- Requirements: `docs/requirements.md`
- UML source diagrams: `docs/design/`
- Architecture decisions: `docs/adr/`
- Architecture quality analysis: `docs/architecture/quality-analysis.md`
- Design patterns: `docs/patterns/`
- AI prompt log: `docs/prompt-log.md`
- Deployment comparison: `docs/deployment-comparison.md`
- Rollback procedure: `docs/rollback.md`

## Important implementation constraints

- Money uses `BigDecimal` in Java and decimal SQL columns.
- Wallet balances are derived from ledger entries.
- Unknown payments retain their funds until the biller outcome is confirmed.
- The payment state machine enforces the lifecycle defined in the Student Brief. The API does not trust the verification level supplied by a caller; the stored customer level is used for daily limits. Agent-assisted payments reserve funds from the agent wallet, as recorded in the team requirements decisions.

This is a coursework demonstration backend, not a production-ready public service: authentication/authorization and external callback signature verification must be added at a trusted gateway before public exposure.
