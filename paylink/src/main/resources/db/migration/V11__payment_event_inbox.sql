IF OBJECT_ID('dbo.ReconciliationPaymentEvent','U') IS NULL
BEGIN
 CREATE TABLE dbo.ReconciliationPaymentEvent(
  EventID bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,
  PaymentID bigint NOT NULL,
  CustomerID bigint NOT NULL,
  Status varchar(20) NOT NULL,
  Reason nvarchar(300) NULL,
  ReceivedAt datetime2(7) NOT NULL CONSTRAINT DF_ReconciliationPaymentEvent_ReceivedAt DEFAULT SYSUTCDATETIME(),
  CONSTRAINT UQ_ReconciliationPaymentEvent UNIQUE(PaymentID,Status)
 );
END;
GO
