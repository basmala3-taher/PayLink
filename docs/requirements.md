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

## US-12: Bill Inquiry and Fee Breakdown

**Requirement:** FR-8  
**Priority:** Must  

**User Story:** As a customer, I want to run a bill inquiry and see the amount, fee, and total before paying, so that I know how much I will be charged.

**Acceptance Criteria:**
- The system must display the bill amount.
- The system must display the applicable fee.
- The system must calculate and display the total amount (bill amount + fee).
- The customer must be able to view these amounts before proceeding with payment.

**Scenario: Successful Bill Inquiry**
-Given the customer has entered the required bill information.
-When the customer runs a bill inquiry.
-Then the system displays the bill amount, fee, and total amount due before payment.

---

## US-13: Wallet Bill Payment

**Requirement:** FR-9  
**Priority:** Must  

**User Story:** As a customer, I want to pay my bill using my wallet, so that I can complete the payment conveniently without using another payment method.

**Acceptance Criteria:**
- The customer must be able to select the wallet as a payment method.
- The system must verify that the wallet has sufficient balance to cover the bill amount.
- The system must deduct the bill amount from the wallet balance upon successful payment.
- The system must display a confirmation message when the payment is successful.
- The system must display an error message if the wallet balance is insufficient.

**Scenario: Successful Bill Payment Using Wallet**
- Given that the customer has an active wallet with sufficient balance.
- When the customer selects the wallet to pay the bill and confirms the payment.
- Then the system deducts the bill amount from the wallet balance and displays a payment success confirmation.

---

## US-14: Duplicate Request Handling

**Requirement:** FR-10  
**Priority:** Must

**User Story:** As a customer, I want repeated requests with the same idempotency key to return the original result, so that the same operation is not executed more than once.

**Acceptance Criteria:**
- The system must identify requests using their idempotency keys.
- The system must recognize repeated requests with the same idempotency key.
- The system must return the original result for repeated requests.
- The system must not execute the same operation more than once when the same idempotency key is reused.

**Scenario: Repeated Request with the Same Idempotency Key**
- Given that the customer has already submitted a request with an idempotency key and received a result.
- When the customer submits the same request again using the same idempotency key.
- Then the system returns the original result without executing the operation again.

---

## US-15: Payment Initiation and Rejection
**Requirement:** FR-11  
**Priority:** Must

**User Story:** As a customer, I want my payment to be validated before processing, so that invalid or unauthorized payments are rejected and valid payments can proceed safely.

**Acceptance Criteria:**
- Every new payment must start in the Initiated state.
- The system must check fraud validation and wallet balance before proceeding.
- If fraud checks pass and the wallet has sufficient funds, the payment must transition from Initiated to FundsHeld.
- If fraud checks fail or the wallet has insufficient funds, the payment must transition from Initiated to Rejected.
- The system must not allow any other transitions from Initiated.

**Scenario 1: Successful Payment Initiation**
- Given that the customer initiates a payment and fraud checks pass and the wallet has sufficient balance.
- When the system validates the payment.
- Then the payment transitions from Initiated to FundsHeld.

**Scenario 2: Payment Rejected Due to Fraud Check Failure**
- Given that the customer initiates a payment and the fraud check fails.
- When the system validates the payment.
- Then the payment transitions from Initiated to Rejected.

**Scenario 3: Payment Rejected Due to Insufficient Funds**
- Given that the customer initiates a payment and the wallet balance is insufficient.
- When the system validates the payment.
- Then the payment transitions from Initiated to Rejected.

---

## US-16: Payment Submission to Biller
**Requirement:** FR-11  
**Priority:** Must

**User Story:** As a customer, I want my validated payment to be sent to the biller, so that the biller can process my payment.

**Acceptance Criteria:**
- Only payments in the FundsHeld state can be sent to the biller.
- When the payment request is sent successfully, the payment must transition from FundsHeld to SentToBiller.
- The system must not allow payments in any other state to transition to SentToBiller.
- The system must not allow any other transitions from FundsHeld.

**Scenario: Payment Successfully Sent to Biller**
- Given that the payment is in the FundsHeld state.
- When the system sends the payment request to the biller.
- Then the payment transitions from FundsHeld to SentToBiller.

---

## US-17: Payment Outcome Handling
**Requirement:** FR-11  
**Priority:** Must

**User Story:** As a customer, I want my payment status to be updated based on the biller's response, so that I know whether my payment was completed, failed, or is still pending confirmation.

**Acceptance Criteria:**
- Only payments in SentToBiller can transition based on the biller's response or timeout.
- If the biller confirms the payment, the payment transitions to Completed.
- If the biller refuses the payment, the payment transitions to Failed.
- If the biller does not respond within the configured timeout, the payment transitions to Unknown.
- The system must not allow any other transitions from SentToBiller.

**Scenario 1: Biller Confirms Payment**
- Given that the payment is in the SentToBiller state.
- When the biller confirms that the payment is successful.
- Then the payment transitions to Completed.

**Scenario 2: Biller Refuses Payment**
- Given that the payment is in the SentToBiller state.
- When the biller refuses the payment.
- Then the payment transitions to Failed.

**Scenario 3: Biller Timeout**
- Given that the payment is in the SentToBiller state.
- When the biller does not respond within the configured timeout.
- Then the payment transitions to Unknown.

---

## US-17: Unknown Payment Resolution
**Requirement:** FR-11  
**Priority:** Must

**User Story:** As a customer, I want payments with an unknown status to be resolved when the biller provides a later response, so that my payment status accurately reflects the final outcome.

**Acceptance Criteria:**
- Only payments in the Unknown state can be resolved through late biller confirmation, retry, callback, or settlement reconciliation.
- If the biller later confirms that the payment was received, the payment must transition from Unknown to Completed.
- If the biller later refuses the payment or reconciliation confirms that the payment was not received, the payment must transition from Unknown to Failed.
- The system must not automatically refund payments in the Unknown state.
- No other transitions from Unknown are allowed.

**Scenario 1: Late Biller Confirmation**
- Given that the payment is in the Unknown state.
- When the biller later confirms that the payment was received.
- Then the payment transitions to Completed.

**Scenario 2: Late Biller Refusal**
- Given that the payment is in the Unknown state.
- When the biller later refuses the payment.
- Then the payment transitions to Failed.

**Scenario 3: Payment Not Found During Reconciliation**
- Given that the payment is in the Unknown state.
- When reconciliation confirms that the biller did not receive the payment.
- Then the payment transitions to Failed.

---

## US-18: Payment Refund
**Requirement:** FR-11  
**Priority:** Must

**User Story:** As a customer, I want my funds to be returned to my wallet when a payment is confirmed to have failed, so that I do not lose money on unsuccessful payments.

**Acceptance Criteria:**
- Only payments in the Failed state can transition to Refunded.
- When the held funds are released to the customer's wallet, the payment must transition from Failed to Refunded.
- The system must not refund payments that are still in Unknown.
- The system must not allow payments in Completed, Rejected, or Refunded to transition to another state.
- The system must not allow any other transitions from Failed.

**Scenario 1: Successful Refund**
- Given that the payment is in the Failed state and the funds are still held.
- When the system releases the held funds back to the customer's wallet.
- Then the payment transitions from Failed to Refunded.

**Scenario 2: Attempt to Refund an Unknown Payment**
- Given that the payment is in the Unknown state.
- When the system attempts to automatically refund the payment.
- Then the system must reject the refund operation and keep the payment in Unknown until its outcome is confirmed.

---

## US-19: Funds Holding 
**Requirement:** FR-12  
**Priority:** Must

**User Story:** As a customer, I want the payment amount to be held in my wallet before contacting the biller, so that the funds are reserved while my payment is being processed.

**Acceptance Criteria:**
- The system must hold the payment amount after successful payment validation and before sending the payment request to the biller.
- The held funds must not be available for other transactions while the payment is being processed.
- The system must keep the funds held while the payment status is Unknown.
- The system must not hold more than the required payment amount.

**Scenario 1: Funds Successfully Held**
- Given that the customer has sufficient wallet balance to pay the bill.
- When the payment is initiated and successfully validated.
- Then the system holds the payment amount before sending the request to the biller.

**Scenario 2: Funds Remain Held While Payment Is Unknown**
- Given that the payment amount is held and the payment status is Unknown.
- When the system has not yet confirmed whether the biller received the payment.
- Then the system keeps the funds held and does not make them available for other transactions.

---

## US-20: Funds Release
**Requirement:** FR-12  
**Priority:** Must

**User Story:** As a customer, I want the held payment amount to be released back to my available wallet balance if the payment fails, so that I do not lose money on unsuccessful payments.

**Acceptance Criteria:**
- The system must release the held funds when the payment is confirmed as Failed.
- The released amount must be returned to the customer's available wallet balance.
- The system must not release funds while the payment status is Unknown.
- The system must not release the same held funds more than once.
- The system must not release funds for payments that are Completed or Rejected.

**Scenario 1: Funds Successfully Released After Payment Failure**
- Given that the payment amount is held in the customer's wallet and the payment status is Failed.
- When the system releases the held funds.
- Then the held amount is returned to the customer's available wallet balance.

**Scenario 2: Funds Are Not Released While Payment Is Unknown**
- Given that the payment amount is held and the payment status is Unknown.
- When the system attempts to release the funds.
- Then the system does not release the funds until the payment outcome is confirmed.

**Scenario 3: Prevent Duplicate Fund Release**
- Given that the held funds have already been released.
- When the system attempts to release the same funds again.
- Then the system must prevent the duplicate release.

---

## US-21: Payment Timeout Handling
**Requirement:** FR-13  
**Priority:** Must

**User Story:** As a customer, I want a payment that times out to be marked as Unknown, so that the system does not assume the payment succeeded or failed without confirmation.

**Acceptance Criteria:**
- The system must detect when the biller does not respond within the configured timeout.
- The system must transition the payment from SentToBiller to Unknown when a timeout occurs.
- The system must keep the payment in Unknown until its outcome is confirmed.
- The system must not automatically release or refund the held funds while the payment is Unknown.

**Scenario 1: Payment Times Out**
- Given that the payment is in SentToBiller.
- When the biller does not respond within the configured timeout.
- Then the system changes the payment status to Unknown.

**Scenario 2: Payment Remains Unknown**
- Given that the payment is in Unknown.
- When the system has not received confirmation from the biller.
- Then the system keeps the payment in Unknown and does not automatically refund the held funds.

---

## US-22: Payment Retry and Re-query
**Requirement:** FR-13  
**Priority:** Must

**User Story:** As a customer, I want the system to re-query payments with an Unknown status according to the defined retry rules, so that the system can determine the actual payment outcome.

**Acceptance Criteria:**
- The system must re-query payments in the Unknown state according to the defined retry rules.
- The system must follow the configured retry intervals and maximum number of attempts.
- The system must re-query the original payment without creating a duplicate payment.
- If the biller confirms that the payment was successful, the payment must transition from Unknown to Completed.
- If the biller confirms that the payment was not received or reconciliation confirms its failure, the payment must transition from Unknown to Failed.
- If the maximum retry attempts are reached without a confirmed outcome, the payment must remain Unknown until its outcome is resolved.

**Scenario 1: Payment Is Successfully Re-queried**
- Given that a payment is in Unknown and another retry attempt is allowed.
- When the scheduled retry time is reached.
- Then the system re-queries the payment status with the biller.

**Scenario 2: Retry Confirms Successful Payment**
- Given that a payment is in Unknown.
- When the biller confirms that the payment was received.
- Then the payment transitions to Completed.

**Scenario 3: Retry Confirms Failed Payment**
- Given that a payment is in Unknown,
- When the biller confirms that the payment was not received,
- Then the payment transitions to Failed.

**Scenario 4: Maximum Retry Attempts Reached**
- Given that a payment is in Unknown and the maximum retry attempts have been reached without a confirmed outcome.
- When another retry attempt is due.
- Then the system stops further automatic retries and keeps the payment in Unknown.

---

## US-23: Asynchronous Callback Handling
**Requirement:** FR-14  
**Priority:** Must

**User Story:** As a customer, I want the system to receive asynchronous payment callbacks from TopUpNet, so that my payment status is updated when the biller provides the final result.

**Acceptance Criteria:**
- The system must accept asynchronous callbacks from TopUpNet.
- The system must process the callback and identify the corresponding payment.
- If TopUpNet sends a success callback, the payment must transition from Unknown to Completed.
- If TopUpNet sends a failure callback, the payment must transition from Unknown to Failed.
- The system must update the payment status according to the payment life cycle.
- The system must not accept invalid or unrecognized callbacks as valid payment results.

**Scenario 1: Successful Payment Callback**
- Given that a payment is in Unknown.
- When the system receives a valid success callback from TopUpNet.
- Then the payment transitions to Completed.

**Scenario 2: Failed Payment Callback**
- Given that a payment is in Unknown.
- When the system receives a valid failure callback from TopUpNet.
- Then the payment transitions to Failed.

**Scenario 3: Invalid Callback**
- Given that the system receives a callback with invalid or unrecognized payment information.
- When the system validates the callback.
- Then the system rejects the callback without changing the payment status.

---

## US-24: Duplicate Callback Prevention
**Requirement:** FR-14  
**Priority:** Must

**User Story:** As a customer, I want the system to ignore duplicate callbacks from TopUpNet, so that the same payment result is not processed more than once.

**Acceptance Criteria:**
- The system must identify callbacks that have already been processed.
- The system must ignore duplicate callbacks without repeating the associated payment operation.
- The system must not change the payment status or wallet balance again when receiving a duplicate callback.
- Processing the same callback multiple times must not result in duplicate financial operations.

**Scenario 1: Duplicate Success Callback**
- Given that the system has already processed a success callback for a payment.
- When TopUpNet sends the same callback again.
- Then the system ignores the duplicate callback and does not process the payment again.

**Scenario 2: Duplicate Failure Callback**
- Given that the system has already processed a failure callback for a payment.
- When TopUpNet sends the same callback again.
- Then the system ignores the duplicate callback and does not release the held funds more than once.

---






## P4-US-01: Payment Status Notifications
**Requirement:** FR-22  
**Priority:** Must

**User Story:**  
As a customer, I want to receive SMS and push notifications when my payment is completed or fails, so that I know the outcome of my payment.

**Acceptance Criteria:**

**Scenario 1: Successful Payment Notification**
- Given that a customer's payment is being processed.
- When the payment status changes to Completed.
- Then the system sends both an SMS and a push notification to the customer.

**Scenario 2: Failed Payment Notification**
- Given that a customer's payment is being processed.
- When the payment status changes to Failed.
- Then the system sends both an SMS and a push notification informing the customer about the failure.

---

## P4-US-02: Retry Failed Notifications
**Requirement:** FR-23  
**Priority:** Should

**User Story:**  
As a system administrator, I want the system to retry failed notifications automatically, so that temporary delivery failures do not prevent customers from receiving payment updates.

**Acceptance Criteria:**

**Scenario 1: Notification Retry**
- Given that a notification delivery attempt fails.
- When the system detects the delivery failure.
- Then the system retries sending the notification up to three additional times.

**Scenario 2: All Retry Attempts Fail**
- Given that the initial delivery attempt and all three retry attempts have failed.
- When the final retry attempt fails.
- Then the system marks the notification as Undelivered.

**Scenario 3: Successful Retry**
- Given that a notification delivery attempt has failed.
- When a subsequent retry succeeds.
- Then the system marks the notification as Delivered and stops further retries.

---

## P4-US-03: Update Payment Fees
**Requirement:** FR-24  
**Priority:** Should

**User Story:**  
As an admin, I want to update payment fee values without redeploying the application, so that I can adjust fees when needed.

**Acceptance Criteria:**

**Scenario 1: Successfully Update Fees**
- Given that an authorized admin wants to change payment fees.
- When the admin submits valid new fee values.
- Then the system saves the updated values without requiring application redeployment.

**Scenario 2: Invalid Fee Values**
- Given that an admin submits invalid fee values.
- When the admin attempts to save the changes.
- Then the system rejects the values and displays a validation error.

---

## P4-US-04: Update Payment Limits
**Requirement:** FR-24  
**Priority:** Should

**User Story:**  
As an admin, I want to update payment limit values without redeploying the application, so that I can adjust transaction restrictions when needed.

**Acceptance Criteria:**

**Scenario 1: Successfully Update Limits**
- Given that an authorized admin wants to change payment limits.
- When the admin submits valid new limit values.
- Then the system saves the updated values without requiring application redeployment.

**Scenario 2: Invalid Limit Values**
- Given that an admin submits invalid payment limit values.
- When the admin attempts to save the changes.
- Then the system rejects the values and displays a validation error.

---

## P4-US-05: Record Money Movements in the Audit Log
**Requirement:** FR-25  
**Priority:** Must

**User Story:**  
As an auditor, I want every money movement to be recorded in an audit log, so that financial activities can be traced and reviewed.

**Acceptance Criteria:**

**Scenario 1: Record a Money Movement**
- Given that a money movement occurs in the system.
- When the operation is successfully processed.
- Then the system records the money movement details in the audit log.

**Scenario 2: Review Money Movement Records**
- Given that money movement records exist in the audit log.
- When an authorized user reviews the audit log.
- Then the system displays the recorded transaction details.

---

## P4-US-06: Record Administrative Actions in the Audit Log
**Requirement:** FR-25  
**Priority:** Must

**User Story:**  
As an auditor, I want every administrative action to be recorded in an audit log, so that changes made by administrators can be tracked.

**Acceptance Criteria:**

**Scenario 1: Record an Administrative Action**
- Given that an admin performs an action in the system.
- When the action is successfully executed.
- Then the system records the action details and the responsible admin in the audit log.

**Scenario 2: Review Administrative Actions**
- Given that administrative action records exist in the audit log.
- When an authorized user reviews the audit log.
- Then the system displays the recorded administrative actions.

---

## P4-US-07: Generate Daily Reconciliation Reports
**Requirement:** FR-26  
**Priority:** Should

**User Story:**  
As a finance administrator, I want the system to generate a daily reconciliation report from a settlement file, so that I can identify differences between settlement records and system payments.

**Acceptance Criteria:**

**Scenario 1: Generate Reconciliation Report**
- Given that a valid settlement file is available.
- When the daily reconciliation process runs.
- Then the system compares the settlement records with the corresponding payment records.

**Scenario 2: Identify Discrepancies**
- Given that differences exist between settlement records and system payment records.
- When the reconciliation report is generated.
- Then the report includes the identified discrepancies.

**Scenario 3: Successful Reconciliation**
- Given that all settlement records match the corresponding payment records.
- When the reconciliation report is generated.
- Then the report indicates that the records are reconciled.

---

## P4-US-08: Request a Refund
**Requirement:** FR-27  
**Priority:** Could

**User Story:**  
As a customer, I want to request a refund for a completed payment, so that I can ask for my money back when needed.

**Acceptance Criteria:**

**Scenario 1: Submit a Refund Request**
- Given that a payment has been completed.
- When the customer submits a refund request for that payment.
- Then the system creates a refund request with a Pending status.

**Scenario 2: Request Refund for an Ineligible Payment**
- Given that a payment has not been completed.
- When the customer attempts to request a refund.
- Then the system rejects the refund request.

---

## P4-US-09: Review and Approve Refund Requests
**Requirement:** FR-27  
**Priority:** Could

**User Story:**  
As a support employee, I want to review and approve or reject customer refund requests, so that refunds are processed only after support approval.

**Acceptance Criteria:**

**Scenario 1: Approve a Refund Request**
- Given that a refund request is Pending.
- When a support employee approves the request.
- Then the system updates its status to Approved and initiates the refund process.

**Scenario 2: Reject a Refund Request**
- Given that a refund request is Pending.
- When a support employee rejects the request.
- Then the system updates its status to Rejected and does not process the refund.

---

## P4-US-10: View Daily Payment and Financial Totals
**Requirement:** FR-28  
**Priority:** Could

**User Story:**  
As an admin, I want to view daily payment and financial totals, so that I can monitor the system's daily financial performance.

**Acceptance Criteria:**

**Scenario 1: View Total Payments**
- Given that payment records are available for a specific day.
- When the admin opens the daily totals report.
- Then the system displays the total number of payments for that day.

**Scenario 2: View Fees and Commissions**
- Given that financial records are available for a specific day.
- When the admin opens the daily totals report.
- Then the system displays the total fees earned and commissions paid.

**Scenario 3: View Failures per Biller**
- Given that failed payment records exist for different billers.
- When the admin opens the daily totals report.
- Then the system displays the number of failed payments for each biller.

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

### NFR-03: Payment Processing Performance
**Priority:** Must

The system must maintain consistent payment processing performance under normal and high workloads, ensuring that payment requests and asynchronous callbacks are processed within the defined response-time targets.

**Acceptance Criteria:**
- At least 95% of payment requests must be processed within the defined response-time target.
- At least 95% of asynchronous callbacks must be handled within the defined processing-time target.
- Payment processing performance must remain stable under high workloads.
- Performance test reports must demonstrate that the system meets these targets.

### NFR-04: Payment Processing Reliability
**Priority:** Must

The system must ensure that failures or timeouts from one biller do not interrupt payment processing for other billers.

**Acceptance Criteria:**
- The system must continue processing payments for available billers when another biller becomes unavailable.
- A biller timeout must not cause the system to incorrectly mark a payment as Completed or Failed.
- Payments with unknown outcomes must remain in the Unknown state until their results are confirmed.
- The system must continue accepting valid asynchronous callbacks to update payment statuses.




### P4-NFR-07: Auditability
The system shall record 100% of money movements in the audit log. Each audit record must include who performed the operation, when it occurred, and why the operation was performed.

**Measurement:** 100% of money movements must have a corresponding audit record.

### P4-NFR-08: Financial Correctness
The system shall prevent double charges and negative wallet balances during concurrent payment requests and duplicate request processing.

**Measurement:** Zero double charges and zero negative wallet balances in concurrency and duplicate-request tests.
