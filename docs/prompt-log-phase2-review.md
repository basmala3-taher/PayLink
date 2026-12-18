# Phase 2 AI review log — prepared from the current code review

These are review decisions made while preparing the current update. The team should add its author, date, exact tool/model and commit/PR link before submission. They are not a substitute for the original dated Phase 1 prompt log.

| Review suggestion | Verdict | Reason |
|---|---|---|
| Mark a payment Refunded whenever a completed payment is refunded | Rejected | The brief makes Completed a final state and only defines Failed → Refunded. A customer-requested refund of a completed payment is a separate Could requirement and needs a separately approved state/flow decision. |
| Treat a biller timeout as Failed and release the hold immediately | Rejected | Section 2.5/2.7 requires Unknown after timeout and held funds until the biller outcome is known. |
| Put ElectroCo v2 field conversion and signing in PaymentService | Rejected | The change request requires changing only the ElectroCo integration. Provider-specific protocol logic belongs in its adapter. |
| Send SMS synchronously and fail the payment if the SMS provider is down | Rejected | The hard case says the payment still completes; notification retries are independent. |
| Use floating-point arithmetic for piasters and fee percentages | Rejected | The brief requires exact decimal money arithmetic; Java uses `BigDecimal` and SQL decimal columns. |
| Add a bill inquiry endpoint that returns the bill amount, fee and total before payment | Accepted for implementation | FR-8 requires the customer to see all three amounts before paying; the implementation records the quote in the existing BillInquiry table. |
| Store fee and limit settings in the database and read them at runtime | Accepted for implementation | FR-24 requires changes without redeploying; the new runtime settings table and admin endpoint support this. |
