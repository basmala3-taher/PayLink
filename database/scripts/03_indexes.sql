
USE PayLinkDB;
GO

-- Search payments by customer
CREATE INDEX IX_Payment_CustomerID
ON Payment(CustomerID);
GO

-- Search payments by agent
CREATE INDEX IX_Payment_AgentID
ON Payment(AgentID);
GO

-- Search payments by status
CREATE INDEX IX_Payment_Status
ON Payment(Status);
GO

-- Search payments by creation date
CREATE INDEX IX_Payment_CreatedAt
ON Payment(CreatedAt);
GO

-- Search wallet by customer
CREATE INDEX IX_Wallet_CustomerID
ON Wallet(CustomerID)
WHERE CustomerID IS NOT NULL;
GO

-- Search wallet by agent
CREATE INDEX IX_Wallet_AgentID
ON Wallet(AgentID)
WHERE AgentID IS NOT NULL;
GO

-- Search inquiries by customer
CREATE INDEX IX_BillInquiry_CustomerID
ON BillInquiry(CustomerID);
GO

-- Search notifications by payment
CREATE INDEX IX_Notification_PaymentID
ON Notification(PaymentID);
GO

-- Search fraud checks by customer
CREATE INDEX IX_FraudCheck_CustomerID
ON FraudCheck(CustomerID);
GO
