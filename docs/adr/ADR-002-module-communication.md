# ADR-002: Explicit Ports and Domain Events for Module Communication

- Status: Accepted
- Context: Payment must call Wallet, Fees and Biller Integration while Notifications and
  Reconciliation react to payment outcomes.
- Decision: Use synchronous application ports for decisions required to complete a payment
  (WalletPort, FeeQuotePort, BillerPaymentPort); publish terminal payment events to RabbitMQ for
  Notifications and Reconciliation consumers.
- Options:
  1. Direct calls for everything — simple but couples Payment to consumers and risks making
     notification outages affect payments.
  2. Ports plus events — explicit contracts and decoupled consumers; requires broker operations, event handling,
     idempotency and observability.
- Consequences: event consumers must be idempotent. Financial state changes remain transactional
  in their owning module. Rabbit queues are durable with a dead-letter queue; a transactional outbox
  remains future work to close the commit-to-publish crash window.
