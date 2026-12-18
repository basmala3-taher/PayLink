# Design Pattern Catalogue

The assignment asks for five patterns that solve real problems. The following mapping reflects the current source layout; it should be checked during code review and individual discussion.

| Pattern | Problem solved | Implementation | Evidence / caveat |
|---|---|---|---|
| State | Restrict payment lifecycle transitions | `payment/state/PaymentState`, `PaymentStates`, `PaymentStateMachine` | Existing Person 2 implementation and state-transition tests |
| Chain of Responsibility | Apply fraud checks in sequence and stop on rejection | `payment/fraud/FraudCheckChain`, `VelocityCheckHandler`, `PaymentLimitCheckHandler` | Existing Person 2 implementation and fraud tests |
| Adapter | Hide each biller's protocol behind one stable payment port | `billerintegration/adapter/*`, `BillerPaymentRouter` | ElectroCo REST/JSON, AquaCo SOAP/XML, TopUpNet REST/callback adapters |
| Strategy | Select fixed, percentage or tiered fee calculation without changing orchestration | `fees/domain/FeeStrategy`, `FixedFeeStrategy`, `PercentageFeeStrategy`, `TieredFeeStrategy` | Selected by `FeeCalculationService`; unit tests cover the calculations |
| Observer | Notify interested components when payment status changes | `PaymentEventPublisherAdapter`, `PaymentEventListener`, `PaymentStatusEvent` | RabbitMQ topic exchange with durable Notifications and Reconciliation queues; the local Spring event path remains available when broker mode is disabled |

## AI-assisted refactoring evidence
For each pattern, the team must add the actual prompt, first AI answer, critique, final diff and test evidence. Do not fabricate a prompt history. Record it in `docs/prompt-log.md` and link the relevant commits/PRs.
