# PayLink – AI Prompt Log

## 1. Team Members

| Person | Name | Responsibility |
|---|---|---|
| Person 1 | Basmala Taher | Requirements, Use Case Diagram, GitHub |
| Person 2 | Reem Sayed | Domain Class Diagram, Spring Boot, Dockerfile |
| Person 3 | Mariam | Pay a Bill Sequence Diagram, ER Diagram, Docker Compose |
| Person 4 | Sagda | Refund Sequence Diagram, Payment State Diagram, GitHub Actions |

---

## Entry 1 – Use Case Diagram

**Responsible:** Basmala Taher

**Task:** Create a Use Case Diagram for PayLink.

**Prompt:**

"Create a UML Use Case Diagram for a digital bill payment system called PayLink. Include Customer, Agent, Admin, Support Employee, and Biller Systems as actors. Include account registration, wallet management, bill inquiry, bill payment, refund requests, fee management, and payment notifications. Show the relationships between actors and use cases."

**AI Output:** An initial Use Case Diagram containing the main actors and system functionalities.

**Team Review:** The team reviewed the actors, use cases, and relationships to ensure they matched the project requirements.

**Final Decision:** The team reviewed and approved the Use Case Diagram after checking its UML relationships.

---

## Entry 2 – Domain Class Diagram

**Responsible:** Reem Sayed

**Task:** Design the main domain classes for PayLink.

**Prompt:**

"Create a UML Domain Class Diagram for PayLink. Include Customer, Agent, Wallet, LedgerEntry, WalletHold, Payment, Biller, Service, BillInquiry, FeePolicy, Commission, Notification, NotificationAttempt, Refund, IdempotencyRecord, FraudCheck, AuditLog, ReconciliationReport, and SettlementRecord. Add important attributes, methods, relationships, and multiplicities."

**AI Output:** A Domain Class Diagram showing the main entities and their relationships.

**Team Review:** The team reviewed the classes, attributes, methods, and associations against the system requirements.

**Final Decision:** The team reviewed the class structure and used it as the basis for the initial Spring Boot design.

---

## Entry 3 – ER Diagram

**Responsible:** Mariam

**Task:** Design the relational database structure.

**Prompt:**

"Create a detailed PlantUML ER Diagram for PayLink using a relational database. Include Customer, Agent, Wallet, Payment, BillInquiry, WalletHold, IdempotencyRecord, Biller, Service, ServiceInputField, FeePolicy, Commission, Notification, NotificationAttempt, FraudCheck, AuditLog, ReconciliationReport, and SettlementRecord. Identify primary keys, foreign keys, data types, and relationships."

**AI Output:** An ER Diagram containing the main database entities, attributes, and relationships.

**Team Review:** The team reviewed primary keys, foreign keys, optional relationships, and database structure.

**Final Decision:** The team reviewed the ER Diagram as the database design reference.

---

## Entry 4 – Payment State Diagram (Correction Example 1)

**Responsible:** Sagda

**Task:** Create the Payment State Diagram.

**Initial Prompt:**

"Create a Payment State Diagram for PayLink showing the payment lifecycle and possible transitions."

**Review Finding:**

During the review, the team identified that the relationship between the Failed and Refunded states needed to be checked against the refund process. The Refund Sequence Diagram ends with a Refunded status, but the submitted Payment State Diagram does not show a corresponding transition.

**Improved Prompt:**

"Review the PayLink Payment State Diagram against the Refund Sequence Diagram and the official assignment transition table. Check whether the Failed and Refunded states are represented consistently. Preserve all official allowed transitions, pay special attention to Unknown, and do not invent unsupported transitions."

**Final Decision:** The team must verify the state transitions against the official assignment before approving the final diagram.

---

## Entry 5 – Refund Sequence Diagram

**Responsible:** Sagda

**Task:** Design the Refund a Failed Payment Sequence Diagram.

**Prompt:**

"Create a PlantUML Sequence Diagram for Refund a Failed Payment in PayLink. Include Customer, Payment API, Payment Service, Biller, Wallet, Ledger, and Audit Log. Show the payment request, biller refusal, payment status update, release of held funds, ledger recording, refund status update, and customer confirmation."

**AI Output:** A sequence diagram showing the payment refusal and release of held funds, followed by the refund confirmation.

**Team Review:** The team reviewed the order of interactions and checked that the refund process was consistent with the payment lifecycle.

**Final Decision:** The team reviewed the sequence and its relationship with the Payment State Diagram.

---

## Entry 6 – Cross-Diagram Consistency Review (Correction Example 2)

**Responsible:** Basmala Taher and Reem Sayed

**Task:** Check consistency between the Domain Class Diagram and ER Diagram.

**Initial Prompt:**

"Compare the PayLink Domain Class Diagram with the ER Diagram and identify missing entities and relationships."

**Review Finding:**

The submitted Domain Class Diagram contains Refund and LedgerEntry classes, while the submitted ER Diagram does not contain corresponding Refund and LedgerEntry entities.

**Improved Prompt:**

"Compare the supplied PayLink Domain Class Diagram and ER Diagram. Identify all classes that require corresponding database entities, especially Refund and LedgerEntry. Report missing entities and relationships without changing the original diagrams automatically. Suggest corrections based on the agreed requirements."

**Final Decision:** The team must decide whether these classes require database tables and update the diagrams consistently.

---

## Team Reflection

The PayLink team used AI tools to assist with requirements analysis, UML diagrams, database design, and software architecture.

The generated suggestions were reviewed by the responsible team members. The team checked diagram relationships, database consistency, payment transitions, and compliance with the assignment requirements.

Final decisions and corrections remained the responsibility of the team.

