```mermaid
sequenceDiagram
    autonumber
    actor Customer as Customer
    participant API as Payment Processing
    participant Catalog as Biller Catalog
    participant Fraud as Fraud Checks
    participant FeeCalc as Fees and Commissions
    participant Wallet as Accounts and Wallet
    participant BillerInt as Biller Integration
    participant Biller as Biller
    participant Notif as Notifications

    Customer->>API: Submit payment with Idempotency-Key
    API->>API: Check Idempotency-Key

    alt Duplicate Idempotency-Key
        API-->>Customer: Return saved payment result
    else New payment
        API->>API: Set state to Initiated
        API->>Catalog: Validate biller, service, and limits
        Catalog-->>API: Validation result

        API->>Fraud: Check status, daily limit, and velocity
        Fraud-->>API: Fraud check result
    end

    opt Fraud check failed
        API->>API: Set state to Rejected
        API-->>Customer: Reject payment with reason
    end

    opt Fraud checks passed
        API->>FeeCalc: Calculate service fee and commission
        FeeCalc-->>API: Fee and commission amounts
        API->>Wallet: Hold total amount in ledger
        Wallet-->>API: Hold status
    end

    opt Insufficient available balance
        API->>API: Set state to Rejected
        API-->>Customer: Reject payment for insufficient funds
    end

    opt Funds held
        API->>API: Set state to FundsHeld
        API->>API: Set state to SentToBiller
        API->>BillerInt: Send payment request
        BillerInt->>Biller: Forward payment (10s timeout)
        Biller-->>BillerInt: Payment response
        BillerInt-->>API: Normalized biller outcome
    end

    alt Biller confirmed
        API->>Wallet: Convert hold to charge and credit fee
        API->>API: Set state to Completed
        API->>Notif: Send receipt (SMS and Push)
        API-->>Customer: Payment completed
    else Biller refused
        API->>Wallet: Release held funds in ledger
        API->>API: Set state to Failed then Refunded
        API->>Notif: Send failure notice (SMS and Push)
        API-->>Customer: Payment failed and refunded
    else Timeout or async pending
        API->>API: Set state to Unknown (keep funds held)
        API->>API: Schedule retries (1m, 5m, 15m) or callback
        API-->>Customer: Payment processing (Unknown)
    end
```
