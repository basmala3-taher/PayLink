# PayLink Module Boundaries

The core financial workflow remains a **modular monolith**. Notifications and Reconciliation are
event-driven consumers on separate RabbitMQ queues within the Compose deployment. Modules use
application services and explicit ports for synchronous work.

| Module | Owns | Public boundary |
|---|---|---|
| accounts | Customer profile and verification level | `AccountService` |
| wallet | Wallet, ledger, holds, top-ups and confirmed-failure releases | `WalletService`, `WalletPort` |
| billercatalog | Biller/service definitions and required input fields | `BillerCatalogService` |
| payment | Payment lifecycle, idempotency, fraud and retries | Existing `PaymentService` |
| billerintegration | Provider protocol translation and callbacks | Existing `BillerPaymentPort` plus adapters |
| fees | Service fee and agent commission policies | Existing `FeeQuotePort` |
| notifications | Delivery channels and retry | Existing `NotificationService` |
| reconciliation | Settlement ingestion and discrepancy reporting | `ReconciliationService` |

## Ownership rules
- Payment owns payment status and payment references.
- Wallet owns balances, ledger entries and hold lifecycle. Payment calls it through `WalletPort`.
- Fees owns fee policy and commission calculation. Payment calls it through `FeeQuotePort`.
- Biller Integration owns provider-specific payloads and protocol handling. Payment calls it through `BillerPaymentPort`.
- Notifications and Reconciliation consume durable RabbitMQ payment events; they do not mutate Payment directly.
- All money values use `BigDecimal` and SQL `DECIMAL(18,2)` (or greater precision where policy rates require it).

## Integration sequence
1. Accounts creates a customer and a basic wallet.
2. Biller Catalog provides biller/service metadata.
3. Fees quotes the service fee.
4. Payment loads the customer verification level from Accounts, performs fraud checks, asks Wallet to hold funds from the customer wallet or agent wallet (for agent-assisted payments), and calls the Biller port.
5. On final success, Wallet confirms the hold; on confirmed failure, Wallet releases it.
6. Payment publishes status events; Notifications and Reconciliation consume events.

The module packages contain the account and wallet operations, provider adapters, fee strategies, notification dispatch and CSV reconciliation implementations. The source packages and tests are the implementation reference; the Student Brief remains the acceptance checklist.
