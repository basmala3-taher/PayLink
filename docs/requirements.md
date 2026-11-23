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

---

## US-12: Pay Electricity Bills Through ElectroCo
**Requirement:** FR-15  
**Priority:** Must

**User Story:**  
As a customer, I want to pay my electricity bill through ElectroCo, so that my bill is paid immediately from my wallet.

**Acceptance Criteria:**

**Scenario: Successful ElectroCo Payment**
- Given a customer with sufficient wallet balance and a valid meter number.
- When the customer pays the electricity bill and ElectroCo confirms the payment.
- Then the system completes the payment and records the biller's confirmation.

**Scenario: ElectroCo Refuses the Payment**
- Given a customer who pays an electricity bill.
- When ElectroCo refuses the payment.
- Then the system marks the payment as failed and informs the customer.

---

## US-13: Pay Water Bills Through AquaCo
**Requirement:** FR-15  
**Priority:** Must

**User Story:**  
As a customer, I want to pay my water bill through AquaCo, so that I can pay all my utilities in one place.

**Acceptance Criteria:**

**Scenario: Successful AquaCo Payment**
- Given a customer with sufficient wallet balance and a valid water account.
- When the customer pays the water bill and AquaCo confirms the payment.
- Then the system completes the payment, even though AquaCo uses a different protocol and format.

**Scenario: AquaCo Rejects the Payment**
- Given a customer who pays a water bill.
- When AquaCo returns an error code, for example because the amount is above the bill amount.
- Then the system marks the payment as failed and shows the customer a clear reason based on the error code.

---

## US-14: Top Up Mobile Balance Through TopUpNet
**Requirement:** FR-15  
**Priority:** Must

**User Story:**  
As a customer, I want to top up a mobile number through TopUpNet, so that I can recharge a phone from my wallet.

**Acceptance Criteria:**

**Scenario: TopUpNet Accepts the Request**
- Given a customer with sufficient wallet balance and a valid phone number.
- When the customer submits a mobile top-up and TopUpNet replies "accepted".
- Then the system keeps the payment pending and the funds held until the final result arrives.

**Scenario: TopUpNet Reports the Final Result**
- Given a mobile top-up that TopUpNet has accepted.
- When TopUpNet later reports "success" or "failed".
- Then the system completes the payment on success, or fails it and releases the hold on failure.

---

## US-15: Isolate Biller Outages
**Requirement:** FR-15  
**Priority:** Must

**User Story:**  
As a customer, I want payments to one biller to keep working when another biller is down, so that an outage at one company does not stop all my payments.

**Acceptance Criteria:**

**Scenario: One Biller Is Unavailable**
- Given one biller is unavailable or not responding.
- When a customer pays a bill for a different biller.
- Then the system processes that payment normally.

---

## US-17: Calculate Fees by Biller Type
**Requirement:** FR-16  
**Priority:** Must

**User Story:**  
As a customer, I want to be charged the correct service fee for each biller type, so that the total I pay is accurate and predictable.

**Acceptance Criteria:**

**Scenario: Fixed Fee for Electricity and Water**
- Given a customer paying an electricity or water bill.
- When the system calculates the fee.
- Then the system applies the fixed fee of 2.50 EGP.

**Scenario: Percentage Fee for Mobile Top-Up**
- Given a customer making a mobile top-up.
- When the system calculates the fee.
- Then the system applies a fee of 1.5% of the amount, with a minimum of 1 EGP.

**Scenario: Tiered Fee for Internet Bills**
- Given a customer paying an internet bill.
- When the system calculates the fee.
- Then the system applies 2 EGP for amounts up to 200 EGP and 4 EGP for amounts above 200 EGP.

**Scenario: Payment During Promotion Period**
- Given a promotion is active for a specific biller on the current date.
- When a customer pays a bill for that biller.
- Then the system sets the service fee to 0.

**Scenario: Payment Outside Promotion Period or Other Biller**
- Given the promotion has not started, has ended, or applies to a different biller.
- When a customer pays a bill.
- Then the system applies the normal fee for that biller.

Note: Promotional zero fee is a proposed feature and is not explicitly included in the project brief. It requires approval before being treated as a confirmed requirement.

---

## US-18: Agent Bill Payment and Commission
**Requirement:** FR-17  
**Priority:** Should

**User Story:**  
As an agent, I want to pay bills on behalf of customers at my terminal and earn a commission on completed payments, so that customers without the app can still use PayLink and I am rewarded for providing this service.

**Acceptance Criteria:**

**Scenario: Successful Agent Payment**
- Given an authorized agent and a customer who wants to pay a bill.
- When the agent submits the payment for the customer and it completes.
- Then the system completes the payment and records that it was made through the agent.

**Scenario: Unauthorized Agent**
- Given a user who is not an authorized agent.
- When the user tries to pay a bill on behalf of a customer.
- Then the system rejects the request.

**Scenario: Commission Credited on Completion**
- Given a payment made through an agent that has completed.
- When the system finalizes the payment.
- Then the system credits the agent's wallet with 40% of the service fee and records a ledger entry.

**Scenario: No Commission for Failed Payments**
- Given a payment made through an agent that failed or was rejected.
- When the payment reaches its final state.
- Then the system does not credit any commission.

---

## US-19: Reject Payments Above Single-Payment and Daily Limits
**Requirement:** FR-18  
**Priority:** Must

**User Story:**  
As a customer, I want the system to enforce my single-payment and daily limits and tell me clearly when a payment amount is not allowed, so that my account is protected and I understand how to correct the payment or my remaining limit.

**Acceptance Criteria:**

**Scenario: Amount Outside Allowed Single-Payment Range**
- Given a customer who submits a payment.
- When the amount is below 5 EGP or above 10,000 EGP.
- Then the system rejects the payment and states the reason.

**Scenario: Daily Limit Exceeded**
- Given a customer whose payments today plus the new payment exceed their limit (5,000 EGP for Basic, 30,000 EGP for Verified).
- When the customer submits the payment.
- Then the system rejects the payment with a clear reason and does not hold any funds.

**Scenario: Payment Within Daily Limit**
- Given a customer whose total including the new payment is within their limit.
- When the customer submits the payment.
- Then the system continues to the next step of processing.

---

## US-20: Block Account After Rapid Payments
**Requirement:** FR-19  
**Priority:** Should

**User Story:**  
As PayLink, I want to temporarily block accounts that make too many payments in a short time, so that fraud and abuse are limited.

**Acceptance Criteria:**

**Scenario: Velocity Limit Exceeded**
- Given an account that has made 5 payments in the last 60 seconds.
- When the account submits another payment.
- Then the system rejects the payment and blocks the account for 10 minutes.

**Scenario: Payment While Temporarily Blocked**
- Given an account that is temporarily blocked.
- When the customer submits a payment.
- Then the system rejects it with a message that the account is blocked.

**Scenario: Block Expires**
- Given an account that was blocked for 10 minutes.
- When the block period ends.
- Then the system allows the customer to pay again.

---

## US-21: Search for a Payment by Reference
**Requirement:** FR-20  
**Priority:** Must

**User Story:**  
As a support employee, I want to search for a payment by its reference, so that I can quickly investigate customer issues.

**Acceptance Criteria:**

**Scenario: Payment Found**
- Given a support employee and an existing payment.
- When the employee searches using the payment reference.
- Then the system displays the payment's details.

**Scenario: Payment Not Found**
- Given a support employee.
- When the employee searches for a reference that does not exist.
- Then the system displays a "not found" message.

---

## US-22: View Full Payment History
**Requirement:** FR-20  
**Priority:** Must

**User Story:**  
As a support employee, I want to see the full history of a payment, so that I can understand what happened at each step.

**Acceptance Criteria:**

**Scenario: Display Payment History**
- Given a support employee viewing a payment.
- When the employee opens its history.
- Then the system displays every state transition with its time, plus related ledger entries and notifications.

---

## US-23: Block and Unblock a Customer Account
**Requirement:** FR-21  
**Priority:** Should

**User Story:**  
As a support employee, I want to block and unblock customer accounts, so that I can stop suspicious activity and restore access when it is resolved.

**Acceptance Criteria:**

**Scenario: Block an Account**
- Given an active customer account.
- When a support employee blocks it.
- Then the system marks the account as blocked, rejects its new payments, and records the action in the audit log.

**Scenario: Unblock an Account**
- Given a blocked customer account.
- When a support employee unblocks it.
- Then the system allows the account to make payments again and records the action in the audit log.

---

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

### NFR-03: Secure Access Control
**Priority:** Must

The system must protect customer and financial data by ensuring that users can only access features and information permitted by their assigned roles.

**Acceptance Criteria:**
- Customers must only be able to access their own accounts, wallets, and payment history.
- Agents must only access the functions and information required to perform their assigned operations.
- Administrative functions must only be accessible to authorized admins.
- The system must reject unauthorized access attempts.

### NFR-04: Payment Response Time
**Priority:** Should

The system must process payment requests and provide timely responses to users under normal operating conditions.

**Acceptance Criteria:**
- The system must respond to a payment request within 3 seconds, excluding delays caused by external biller services.
- The system must display the current payment status to the customer.
- The system must remain responsive when multiple customers submit payment requests simultaneously.
  
