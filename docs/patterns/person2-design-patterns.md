# Person 2 — Design pattern notes

Format required : problem, code before, AI refactoring
prompt and answer, critique, final code. 

## Pattern map

| Pattern | Problem it solves | Folder / classes |
|---|---|---|
| State | The payment life cycle  must allow only the listed transitions | `payment/state/PaymentState`, `PaymentStates`, `PaymentStateMachine` |
| Chain of Responsibility | Fraud rules (velocity / blocked account, limits) must be separate, ordered and extendable | `payment/fraud/FraudCheckHandler`, `VelocityCheckHandler`, `PaymentLimitCheckHandler`, `FraudCheckChain` |
| Architecture pattern — Ports and Adapters (hexagonal) | Payment logic must not depend on Wallet, Biller, Fee or the database | `payment/application/port/out/*`, `payment/infrastructure/persistence/*` |
| Retry scheduling (supporting mechanism, not counted among the five design patterns) | Persist and execute delayed Unknown-payment inquiries | `payment/retry/RetrySchedule`, `PaymentRetryScheduler` |

## 1. State

**Problem.** Only the transitions of brief section 2.5 are legal, and Completed, Rejected and
Refunded are final. The transitions must be easy to review against the brief.

**Code before.** One `Map<PaymentStatus, Set<PaymentStatus>>` inside `PaymentStateMachine`.
It worked, but it is a lookup table, not a State pattern: a status had no behavior or identity.

**AI refactoring prompt.** "Refactor PaymentStateMachine into the State pattern. Keep the public
API (`canTransition`, `transition`) and the exact transition table of the brief. Do not add
transitions."

**AI answer (summary).** One class per status implementing `PaymentState`, a registry, and the
machine delegating to the current state.

**Critique.** Accepted the structure. Checked that no transition was added (`PaymentStatesTest`
compares every status with the brief table). Kept the three final statuses in one small
`FinalState` class instead of three empty classes (unnecessary code). Did not let states mutate
the `Payment` or call the wallet: side effects stay in `PaymentService`, because state objects
that call ports would hide money movements.

**Final code.** `payment/state/PaymentState.java`, `PaymentStates.java`; `PaymentStateMachine`
now asks `PaymentStates.of(current).canMoveTo(next)`. Tests: `PaymentStatesTest`,
`PaymentStateMachineTest`.

## 2. Chain of Responsibility

**Problem.** The brief lists "daily limit, velocity and blocked-account checks as a chain of
rules". Rules must be ordered (velocity before limits), each stops the request independently,
and a new rule must not change `PaymentService`.

**Code before.** `PaymentService` called `VelocityRule` and `PaymentLimitRule` one after the
other with two `if` blocks and different exception types inline.

**AI refactoring prompt.** "Refactor the fraud checks into a Chain of Responsibility. Handlers
share one immutable context, stop at the first BLOCKED verdict, and the service keeps its
current HTTP behavior (409 for velocity, 400 for limits)."

**AI answer (summary).** Abstract `FraudCheckHandler` with `setNext`, two handlers wrapping the
existing rules, a `FraudCheckChain` that builds the default order.

**Critique.** Kept the existing rule classes unchanged (they already have tests) and wrapped
them, instead of rewriting their logic inside handlers. The first AI draft threw exceptions
from inside handlers, which would make rules hard to test and would skip recording the
rejection; changed so handlers return a `FraudVerdict` and the service decides what to record
and throw. A rejected payment is now persisted as `Initiated -> Rejected` with a reason.

**Final code.** `payment/fraud/*Handler.java`, `FraudCheckChain`, `FraudContext`,
`FraudVerdict`. Tests: `FraudCheckChainTest` (order, stop at first block, adding a custom rule).

## 3. Ports and Adapters

`PaymentService` depends only on interfaces (`WalletPort`, `BillerPaymentPort`, `FeeQuotePort`,
`PaymentEventPublisher`, repository ports). Person 1, 3 and 4 supply the implementations. In
tests the ports are replaced by fakes (`PaymentServiceHardCasesTest`).

## 4. Retry scheduling (not counted among the five patterns)

A `RetrySchedule` (payment reference, attempt number, due time) is stored in the database and
executed later by `PaymentRetryScheduler`. It survives restarts, unlike an in-memory timer.
