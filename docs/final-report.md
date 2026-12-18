# PayLink — Final Year Work Report (submission draft)

> **Evidence status:** This report describes the source tree and implementation. It deliberately does not invent a CI result, measured coverage percentage, load-test result, Git TDD history, or successful deployment. Replace the evidence checklist with the team's actual outputs after running the commands in `docs/verification-runbook.md`. The demo video is produced separately by the team.

## 1. System overview

PayLink is a Spring Boot 4 / Java 21 backend for wallet-based bill payments. It uses SQL Server with Flyway migrations, a modular monolith for core money workflows, three biller mocks, and RabbitMQ for terminal payment events consumed by Notifications and Reconciliation.

## 2. Architecture

Core modules are Accounts and Wallet, Biller Catalog, Payment Processing, Biller Integration, Fees and Commissions. Payment Processing calls stable output ports for wallet, fee and biller operations. The persisted customer verification level is used for limit checks; an agent-assisted payment reserves funds from the agent wallet. ElectroCo REST/JSON, AquaCo SOAP-style XML and TopUpNet REST/callback protocols are isolated behind adapters. Notifications and Reconciliation consume terminal payment events through separate durable RabbitMQ queues. The Reconciliation event inbox is idempotent by payment/status.

See `docs/adr/` and `docs/architecture/` for decisions, trade-offs and known limitations. RabbitMQ delivery currently has a direct-publish crash window because a transactional outbox is not implemented.

## 3. Requirements and functionality

The requirements pack is in `docs/requirements.md`. The API includes customer/account operations, biller/service catalogue operations, wallet/payment operations, callbacks, payment history, settlement upload, bill inquiry and runtime fee/limit settings. Bill inquiry returns the bill amount, fee and total before payment for ElectroCo/AquaCo; TopUpNet is prepaid and accepts a supplied top-up amount. The optional Could stories for completed-payment refund approval and daily financial totals are not part of this minimum implementation; failed biller payments are refunded by releasing the held wallet funds and transitioning Failed → Refunded.

## 4. Design patterns

The five implemented patterns and their mapping, prompts, representative AI answers and critiques are documented in `docs/patterns/pattern-evidence-workbook.md`: State, Chain of Responsibility, Adapter, Strategy and Observer. Team members must link the actual commits/PRs and validate the review notes.

## 5. Tests and quality

Automated tests are in `paylink/src/test`. The build runs JaCoCo and now enforces at least 70% line coverage over the configured domain packages during `mvn clean verify`. The actual percentage and the eight hard-case outcomes must be copied from the team's run; no percentage is asserted here.

The API is a coursework demonstration and does not implement authentication/authorization; admin and callback routes must be protected by a trusted gateway before public exposure.

The 100 payments/second for one minute target requires a separate load test. The report must include throughput, p95/p99 latency, errors and test environment. The resilience tests should include one biller being unavailable while another remains usable.

## 6. CI/CD and deployment

GitHub Actions runs Maven verification, Checkstyle, coverage artifact upload and Docker image builds on pushes and pull requests. On `main`, a self-hosted runner deploys the Compose stack, checks `/actuator/health` and attempts application-image rollback to the last known-good tag. See `docs/rollback.md`.

## 7. ElectroCo v2 change

ElectroCo v2 is selected with `ELECTROCO_API_VERSION=2`. The adapter performs HMAC request signing and converts EGP decimal amounts to piasters. The mock validates signatures and supports the v2 request shape. The change-request implementation is localized to Biller Integration/configuration and the mock contract; the Payment Processing port remains provider-neutral. Team members should attach a diff from the Phase 1 tag to prove the exact historical file list.

## 8. Deployment comparison

The dated compute-only estimates and assumptions are in `docs/deployment-comparison.md`. They exclude SQL database, persistent storage, broker, backups, network egress and monitoring; use the provider calculator for a full estimate.

## 9. AI lessons

AI helped draft adapters, tests, documentation and CI changes, but suggestions that violated the payment state machine, timeout semantics, adapter boundary or exact-decimal rule were rejected. See `docs/prompt-log-phase2-review.md` and the original `docs/prompt-log.md`. Team members should add actual tool/model/date and commit links.

## 9a. Late fixes (after the first code review)

See `docs/final-fixes.md`: fee income ledger, commission written atomically with the wallet debit (it was previously rejected by a database constraint), reconciliation of Unknown payments and of payments missing from the settlement file, persisted notification attempts, staff/callback secrets, serialised callbacks, a k6 load test and a SQL Server integration test.

## 10. Submission evidence to attach

- Actual `mvn clean verify` output and JaCoCo report showing the enforced domain coverage.
- Automated test evidence for each of the eight hard cases.
- Git history proving test-first, implementation, cleanup for at least three features.
- Successful Compose startup with SQL Server, all mocks, RabbitMQ and app health.
- Load-test result for 100 payments/second for 60 seconds.
- Main-branch protection and PR review configuration screenshots/links.
- Actual before/after diff for ElectroCo v2 and final team-reviewed pattern prompts/critique.
- The 8-minute demo video is supplied separately by the team.
