# Five design patterns — implementation and review evidence

This workbook describes the code currently in this repository. The prompt/answer sections are reproducible AI-assisted refactoring records prepared for team review; they are not represented as verbatim historical chat transcripts. The team should attach the actual PR/commit IDs and confirm the critique in its own words before submission.

## Mapping

| Pattern | Implementation folders/classes | Why it is used |
|---|---|---|
| State | `payment/state/` | Encapsulates the legal payment lifecycle transitions from the brief. |
| Chain of Responsibility | `payment/fraud/` | Runs velocity/blocking and amount/daily-limit checks in order. |
| Adapter | `billerintegration/adapter/`, `billerintegration/application/` | Keeps REST/JSON, SOAP/XML and callback protocols out of Payment Processing. |
| Strategy | `fees/domain/`, `fees/application/` | Selects fixed, percentage and tiered fee algorithms. |
| Observer | `notifications/` | Reacts to payment terminal-status events without putting message delivery in the payment transaction. |

## 1. State

**Problem.** Section 2.5 allows only Initiated → FundsHeld/Rejected, FundsHeld → SentToBiller, SentToBiller → Completed/Failed/Unknown, Unknown → Completed/Failed, and Failed → Refunded. Completed, Rejected and Refunded are final.

**Before.** A transition lookup table inside the machine made the legal transition list less explicit and encouraged callers to treat status as a freely assignable field.

**Refactoring prompt.** “Refactor the payment lifecycle to the State pattern. Preserve the exact transitions in the supplied table; do not add transitions or move wallet side effects into state objects. Keep the existing public machine API and add tests for every legal and illegal transition.”

**Representative AI answer.** Introduce a `PaymentState` contract, concrete state objects/registry and a `PaymentStateMachine` that delegates transition checks to the current state.

**Critique.** The state objects should decide legality only. They must not debit/refund wallets or call billers: those are application-service responsibilities. Final states should remain final, and tests must compare the full matrix to the brief.

**Final code.** `payment/state/PaymentState.java`, `PaymentStates.java`, `PaymentStateMachine.java`. Tests: `PaymentStateMachineTest`, `PaymentStatesTest`.

## 2. Chain of Responsibility

**Problem.** Fraud checks must evaluate velocity/block status and payment limits in a predictable order and stop on the first rejection.

**Before.** `PaymentService` had to coordinate separate checks directly, so adding another rule would require editing orchestration code.

**Refactoring prompt.** “Create a Chain of Responsibility for fraud checks. Use an immutable context and a verdict result. Preserve the existing rejection reasons and ensure the first blocked verdict stops the chain.”

**Representative AI answer.** Add a handler contract with a next handler, wrap the existing velocity and payment-limit rules, and compose them in `FraudCheckChain`.

**Critique.** Handlers should return a verdict, not throw HTTP exceptions. HTTP mapping and persistence belong outside the chain. Do not duplicate the existing rule calculations in handlers.

**Final code.** `payment/fraud/FraudCheckHandler.java`, `VelocityCheckHandler.java`, `PaymentLimitCheckHandler.java`, `FraudCheckChain.java`. Tests: `FraudCheckChainTest`, `PaymentLimitRuleTest`, `VelocityRuleTest`.

## 3. Adapter

**Problem.** ElectroCo uses REST/JSON (including its signed v2 protocol), AquaCo uses XML over HTTP, and TopUpNet completes asynchronously by callback. Payment Processing must not know these details.

**Before.** Without an adapter boundary, provider-specific payload fields, status names and protocol errors would leak into payment orchestration.

**Refactoring prompt.** “Define one stable biller adapter contract for submit/status inquiry and bill inquiry. Implement ElectroCo JSON, AquaCo XML and TopUpNet callback adapters. Keep provider-specific field mapping and error conversion inside each adapter.”

**Representative AI answer.** Introduce `BillerAdapter` and a router keyed by biller code; each adapter maps provider responses to `BillerPaymentResult`.

**Critique.** A router should not contain provider-specific `if/else` payload mapping. ElectroCo v2 signing and piaster conversion must remain in the ElectroCo adapter. AquaCo XML parsing must disable external entities. TopUpNet is prepaid and does not expose a due-bill inquiry; its amount is supplied by the customer.

**Final code.** `billerintegration/adapter/` and `BillerPaymentRouter`. Tests: `AquaCoAdapterTest`, `BillerPaymentRouterTest`; new bill inquiry response validation test: `BillInquiryResultTest`.

## 4. Strategy

**Problem.** Fee rules differ by service: fixed for electricity/water, percentage with minimum for mobile top-up, tiered for internet, and a promotion override.

**Before.** A single growing conditional block would combine the calculation algorithms with payment orchestration and make new fee types risky.

**Refactoring prompt.** “Extract fee algorithms behind a FeeStrategy interface. Implement fixed, percentage-with-minimum and tiered strategies. Keep rounding to two decimal places with HALF_UP and apply a configured promotion before normal calculation.”

**Representative AI answer.** Create a strategy interface and one implementation per fee type; let the fee service select the strategy.

**Critique.** Do not use `double`; money must remain `BigDecimal`. Keep the promotion decision outside the individual strategies. Fee and limit values must be read from runtime settings so an administrator can change them without rebuilding the app.

**Final code.** `fees/domain/FeeStrategy.java`, `FixedFeeStrategy.java`, `PercentageFeeStrategy.java`, `TieredFeeStrategy.java`, `FeeCalculationService.java`. Tests: `FeeStrategyTest`.

## 5. Observer

**Problem.** Customers need SMS and push notifications when a payment completes or fails, but notification-provider failure must not reverse a completed payment.

**Before.** Calling a provider inline from payment processing would couple the payment result to notification availability.

**Refactoring prompt.** “Publish a payment-status event after a terminal status change. Let notification handling subscribe to the event, build the message, and use its own bounded retry policy. Notification errors must not escape into the payment transaction.”

**Representative AI answer.** Publish a `PaymentStatusEvent` and subscribe with a listener that delegates to `NotificationService`.

**Critique.** The first local implementation used only in-process events, which could not deliver across process boundaries. The Phase 2 update adds RabbitMQ queues and separate notification/reconciliation consumers. Direct publish still lacks a transactional outbox, so a database-commit/broker-publish crash window remains; exactly-once delivery is not claimed.

**Final code.** `notifications/RabbitEventConfiguration.java`, `PaymentEventPublisherAdapter.java`, `PaymentBrokerNotificationListener.java`, `reconciliation/application/PaymentEventInboxListener.java`, and the Compose RabbitMQ service. Tests: `NotificationServiceTest`; the broker path still requires an integration run against the Compose stack before submission.

## Evidence still to attach

- Link each pattern to the team's actual PR/commit and test run.
- Keep the actual prompt/answer transcript if the course expects verbatim AI history.
- Do not claim an event broker is deployed until a broker-backed consumer is included in the running Compose stack and integration-tested.
