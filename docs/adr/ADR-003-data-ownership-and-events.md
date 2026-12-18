# ADR-003: Data Ownership and Event-Driven Evolution

- Status: Accepted
- Context: Multiple modules need payment information, but shared writes would make consistency
  and ownership unclear.
- Decision: Each module owns its tables. Payment owns Payment and PaymentStatusHistory; Wallet
  owns Wallet, WalletHold and WalletLedgerEntry; Biller Catalog owns Biller and Service metadata;
  Fees owns FeePolicy and Commission; Notifications owns delivery records; Reconciliation owns
  reports and settlement records. Cross-module writes go through the owning module's interface.
- Options:
  1. Shared tables with unrestricted writes — easy initially but creates coupling and weak audit.
  2. Module-owned data with contracts/events — clearer ownership and evolvability, with additional
     mapping and eventual-consistency considerations.
- Consequences: payment events carry identifiers and status, not mutable entity objects. A durable
  broker/outbox is required before claiming reliable cross-process delivery.
