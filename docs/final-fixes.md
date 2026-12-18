# Late fixes made after the code review

Each item lists the problem, the change, and the files, so the final report can show exactly what moved.

| # | Problem found | Change | Main files |
|---|---|---|---|
| 1 | PayLink's own fee income was never recorded (brief section 2.2, step 7) | New `PlatformLedgerEntry` table (`FEE_INCOME`, `COMMISSION_PAYOUT`, one row per payment and type, audited by a trigger). Written in the same transaction as the wallet debit. | `V12__platform_fee_income.sql`, `CommissionService`, `WalletPortAdapter` |
| 2 | Agent commission was inserted with status `Paid`, which the `CK_Commission_Status` constraint rejects (allowed: Pending, Credited, Cancelled); the error was swallowed, so no commission was ever paid. It also lived in the Notifications module. | Status is now `Credited`; the credit moved into the wallet transaction, out of Notifications. | `CommissionService`, `PaymentEventPublisherAdapter` |
| 3 | Reconciliation compared in one direction only and never resolved Unknown payments | Two-way comparison; Unknown -> Completed/Failed from the file; Unknown missing from the file -> Failed after a 30-minute grace period; Completed missing from the file is flagged; biller status words (SUCCESS, PAID, REFUSED...) are mapped onto PayLink statuses. | `ReconciliationService`, `ReconciliationServiceTest` |
| 4 | `Notification` and `NotificationAttempt` tables were never written, so "undelivered" was lost | `NotificationRecorder` writes each notification and every attempt; a recorder failure never breaks delivery. | `NotificationService`, `JdbcNotificationRecorder`, listeners, `NotificationServiceTest` |
| 5 | Admin, support and callback endpoints were open to everyone | Shared-secret filter: `X-Api-Key` for staff routes, `X-Callback-Secret` for the callback. Switched on in Compose. | `ApiKeyFilter`, `ApiKeyFilterTest`, `docker-compose.yml`, `mock_biller.py` |
| 6 | Two simultaneous callbacks could race (hard case 6) | Per-reference striped lock; the second callback sees the final state and is ignored. | `PaymentService`, `PaymentServiceCallbackRetryTest` |
| 7 | No load test, no test against the real database | `loadtest/payments.js` (k6) and `SqlServerWalletIntegrationTest` (concurrent holds, fee income, release) with a CI job. | `loadtest/`, `docs/load-test.md`, `ci.yml` |

## Known limits (be honest about them in the report)

- Customer endpoints (balance, ledger, pay) still trust the caller: there is no customer login. A gateway or JWT is the next step.
- Callbacks are serialised per process only; several app instances would need a database row lock.
- The RabbitMQ publish has no transactional outbox (a crash between commit and publish can lose an event).
- Refund of a Completed payment (FR-27, Could) and the admin dashboard (FR-28, Could) are not implemented.
- Flyway migrations only move forward: the rollback script restores the previous application image, not the database schema.
- These changes were written and syntax-checked without being able to run Maven or Docker. Run `mvn clean verify`, `docker compose up -d --build` and the SQL Server integration test before you submit.
