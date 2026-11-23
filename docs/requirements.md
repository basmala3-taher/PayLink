# PayLink – Requirements

## 1. Problem Summary

PayLink is a bill-payment and digital wallet backend system that allows customers in Egypt to pay their utility bills, including electricity, water, mobile, and internet bills, using their digital wallets.

The system also supports payments through agents, who can complete transactions on behalf of customers.

PayLink aims to provide a reliable and secure payment process by managing customer wallets, checking bill details, calculating service fees, processing payments through different billers, and tracking payment statuses.

The system must handle different biller integration methods, prevent duplicate payments, maintain accurate wallet balances, and manage failed or delayed transactions. It also provides notifications to customers and maintains records of financial operations for auditing and reconciliation.

## 2. Stakeholders

| Stakeholder | Description |
|---|---|
| Customer | Registers, manages a wallet, views bills, and makes bill payments. |
| Agent | Adds cash to customer wallets and makes payments on behalf of customers. |
| Admin | Manages billers, services, fees, limits, and system settings. |
| Support Employee | Searches for payments, handles customer issues, and manages account-related problems. |
| Biller Companies | Provide bill information and process bill payments. |
| PayLink Company | Owns, operates, and maintains the PayLink platform. |




# PayLink – User Stories

## US-01: Customer Registration
**Requirement:** FR-1  
**Priority:** Must

**User Story:**  
As a customer, I want to register for a PayLink account, so that I can use the platform's wallet and bill payment services.

**Acceptance Criteria:**

**Scenario: Successful Registration**
- Given a customer who does not have a PayLink account.
- When the customer submits valid registration information.
- Then the system creates a new customer account and assigns the Basic verification level.

**Scenario: Registration with Invalid Information**
- Given a customer who wants to register.
- When the customer submits missing or invalid required information.
- Then the system rejects the registration and displays an appropriate error message.

---

## US-02: Upgrade Customer Verification Level
**Requirement:** FR-2  
**Priority:** Should

**User Story:**  
As a customer, I want to upgrade my verification level, so that I can benefit from higher transaction limits.

**Acceptance Criteria:**

**Scenario: Successful Verification Upgrade**
- Given a customer with a Basic verification level.
- When the customer submits the required verification information and it is approved.
- Then the system upgrades the customer's verification level to Verified and applies the higher limits.

---

## US-03: View Wallet Balance
**Requirement:** FR-3  
**Priority:** Must

**User Story:**  
As a customer, I want to view my wallet balance, so that I can know how much money is available and how much is currently held.

**Acceptance Criteria:**

**Scenario: Display Wallet Balance**
- Given a customer who has a PayLink wallet.
- When the customer opens the wallet page.
- Then the system displays the available balance and the held balance separately.

---

## US-04: View Transaction History
**Requirement:** FR-3  
**Priority:** Must

**User Story:**  
As a customer, I want to view my transaction history, so that I can track my previous wallet activities.

**Acceptance Criteria:**

**Scenario: Display Transaction History**
- Given a customer who has completed wallet transactions.
- When the customer opens the transaction history page.
- Then the system displays the customer's transactions with their relevant details.

---

## US-05: Top Up Wallet Using Simulated Card
**Requirement:** FR-4  
**Priority:** Must

**User Story:**  
As a customer, I want to top up my wallet using a simulated card payment, so that I can add money to my wallet.

**Acceptance Criteria:**

**Scenario: Successful Card Top-Up**
- Given a customer with a valid PayLink wallet.
- When the customer submits a valid top-up amount and the simulated card payment succeeds.
- Then the system adds the amount to the customer's wallet and records the transaction.

**Scenario: Failed Card Top-Up**
- Given a customer who wants to top up their wallet.
- When the simulated card payment fails.
- Then the system does not add money to the wallet and informs the customer that the top-up failed.

---

## US-06: Top Up Wallet Through an Agent
**Requirement:** FR-4  
**Priority:** Must

**User Story:**  
As a customer, I want to top up my wallet through an agent using cash, so that I can add money without using a card.

**Acceptance Criteria:**

**Scenario: Successful Agent Cash Top-Up**
- Given a customer who wants to add money to their wallet.
- When an authorized agent completes a cash top-up for the customer.
- Then the system adds the specified amount to the customer's wallet and records the transaction.

---

## US-07: Record Wallet Balance Changes in the Ledger
**Requirement:** FR-5  
**Priority:** Must

**User Story:**  
As a system, I want every wallet balance change to create a ledger entry, so that all financial operations are accurately recorded and wallet balances can be calculated from the ledger.

**Acceptance Criteria:**

**Scenario: Record a Balance Change**
- Given a customer's wallet balance is changed by a financial operation.
- When the operation is successfully processed.
- Then the system creates a ledger entry containing the transaction details.

**Scenario: Calculate Wallet Balance**
- Given a wallet with recorded ledger entries.
- When the system calculates the wallet balance.
- Then the system calculates the balance using the ledger entries.

---

## US-08: Add Billers and Services
**Requirement:** FR-6  
**Priority:** Must

**User Story:**  
As an admin, I want to add new billers and their services, so that customers can use more bill payment services.

**Acceptance Criteria:**

**Scenario: Successfully Add a Biller**
- Given an admin with permission to manage billers.
- When the admin submits valid information for a new biller and its services.
- Then the system adds the biller and its services to the catalog.

---

## US-09: Edit Biller and Service Information
**Requirement:** FR-6  
**Priority:** Must

**User Story:**  
As an admin, I want to edit biller and service information, so that the catalog stays up to date.

**Acceptance Criteria:**

**Scenario: Successfully Edit Biller Information**
- Given an existing biller or service in the catalog.
- When the admin updates its information with valid values.
- Then the system saves the updated information.

---

## US-10: Disable Billers and Services
**Requirement:** FR-6  
**Priority:** Must

**User Story:**  
As an admin, I want to disable billers and services, so that customers cannot use unavailable services.

**Acceptance Criteria:**

**Scenario: Successfully Disable a Biller or Service**
- Given an active biller or service in the catalog.
- When the admin disables it.
- Then the system changes its status to disabled.

---

## US-11: View Available Billers and Required Input Fields
**Requirement:** FR-7  
**Priority:** Must

**User Story:**  
As a customer, I want to view the available billers and the input fields required by each one, so that I can provide the correct information when paying a bill.

**Acceptance Criteria:**

**Scenario: Display Available Billers**
- Given a customer who wants to pay a bill.
- When the customer opens the biller catalog.
- Then the system displays the available active billers and their services.

**Scenario: Display Required Input Fields**
- Given a customer who selects a specific biller or service.
- When the customer opens its payment details.
- Then the system displays the input fields required by that biller or service.


## 3. Non-Functional Requirements (NFRs)

### NFR-01: Wallet Balance Consistency
**Priority:** Must

The system must prevent negative wallet balances and duplicate charges, even when multiple payment requests are processed concurrently.

**Acceptance Criteria:**
- The system must ensure that concurrent payment requests cannot cause the wallet balance to become negative.
- Duplicate payment requests must not result in duplicate financial deductions.
- All wallet balance updates must remain consistent.

### NFR-02: Financial Auditability
**Priority:** Must

The system must maintain a complete audit record for 100% of money movements.

**Acceptance Criteria:**
- Every money movement must generate an audit record.
- Each audit record must include who performed the operation, when it occurred, and why it was performed.
- Audit records must be available for authorized review.
