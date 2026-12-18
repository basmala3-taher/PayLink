# Submission checklist (things only the team can produce)

Do these honestly; the brief grades judgement and evidence, and invented evidence is academic misconduct.

## Before tagging `final` (due Friday 18 December)

- [ ] `mvn -f paylink/pom.xml clean verify` is green. Save the output and the JaCoCo report (`paylink/target/site/jacoco`); copy the real coverage percentage into the report.
- [ ] `cp .env.example .env && docker compose up -d --build` starts the whole stack; `curl http://localhost:8080/actuator/health` is UP. If the app fails to start, check the Jackson/`ObjectMapper` setup first (Spring Boot 4 uses Jackson 3 by default; `PaymentProcessingConfiguration` defines a Jackson 2 `ObjectMapper`).
- [ ] The `integration-sqlserver` CI job passes once (or run `SqlServerWalletIntegrationTest` locally). When it does, remove `continue-on-error: true` from that job.
- [ ] Run the k6 load test and fill in the table in `docs/load-test.md` with your real numbers.
- [ ] One automated test for each of the 8 hard cases: list the test names in the report (hard-case table in `docs/final-report.md`).
- [ ] ElectroCo v2: set `ELECTROCO_API_VERSION=2`, rebuild, pay once, and put the `git diff --stat` of that change in the report to show that only the integration changed.
- [ ] Main branch protected, PR reviews on, instructor and TAs added: take a screenshot for `docs/repository-protection.md`.
- [ ] Self-hosted runner online; a push to `main` deploys, health-checks and can roll back. Screenshot the green run.
- [ ] Record the 8-minute demo video: pay a bill through a mock biller, a failed payment being refunded, the pipeline deploying.
- [ ] Final report is at most 15 pages and names who led requirements, quality/DevOps and architecture.

## Evidence that cannot be created afterwards

- **TDD history**: for at least 3 features the git log must show failing test, then code, then cleanup. If your history does not show this, say so in the report instead of rewriting history.
- **Prompt log** (`docs/prompt-log.md`): every entry needs date, author, tool and model, the prompt, a summary of the answer and an honest verdict (accepted, fixed, rejected, with the reason). The Phase 1 entries have no date, tool or verdict column; add them from what really happened. `docs/prompt-log-phase2-review.md` is a draft: add real authors, dates and PR links.
  If you used an AI assistant for the changes in `docs/final-fixes.md`, log those prompts too, including what you checked, fixed or rejected.
- Name the AI tool in the commit message when AI wrote more than half of a change, and make sure every teammate can explain each file for the individual discussion.

## Before the individual discussion

Each person should be able to explain: the payment life cycle and where each transition happens in `PaymentService`; why Unknown never refunds automatically; how idempotency is enforced (unique index); the ledger and hold mechanics in `WalletPortAdapter`; how ElectroCo v2 is isolated; and how to add a biller with a test (hard case 8).
