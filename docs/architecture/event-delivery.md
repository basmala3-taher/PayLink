# Event delivery — Phase 2 implementation

The Docker Compose profile runs RabbitMQ (`rabbitmq:3.13-management`). The payment module publishes terminal payment events to the durable topic exchange `paylink.payment.events` using routing key `payment.terminal`.

Two durable queues are bound to the event:

- `paylink.notifications`: `PaymentBrokerNotificationListener` dispatches SMS, push and optional email through `NotificationService`, whose provider retry policy is bounded.
- `paylink.reconciliation`: `PaymentEventInboxListener` stores terminal payment events in the reconciliation-owned `ReconciliationPaymentEvent` inbox. A unique `(PaymentID, Status)` key makes redelivery idempotent and gives reconciliation a durable event trail to correlate with settlement imports.

Both queues dead-letter rejected messages to `paylink.events.dead-letter` through `paylink.events.dead`. The consumer container is configured not to endlessly requeue rejected messages. Operators should inspect the dead-letter queue and replay only after correcting the cause.

`PAYLINK_EVENTS_BROKER_ENABLED=true` is enabled by Compose. Outside Compose, the default is `false`, which retains the local Spring application-event path for lightweight development and unit tests.

## Delivery guarantees and limits

- RabbitMQ queues are durable and messages are routed to durable queues.
- Reconciliation inbox writes are idempotent for duplicate terminal events.
- Notification retries are bounded by the existing notification service; provider failure does not change the payment result.
- This version publishes directly to RabbitMQ after the payment status change. It does **not** yet implement a transactional outbox or publisher-confirm recovery. A process crash between database commit and broker publish can therefore lose an event. Do not claim atomic exactly-once delivery; the next reliability improvement is an outbox with publisher confirms and a monitored replay process.
