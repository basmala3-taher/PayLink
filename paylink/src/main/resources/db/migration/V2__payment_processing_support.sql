-- Add biller reference to Payment for reconciliation.
ALTER TABLE dbo.Payment
ADD BillerReference VARCHAR(100) NULL;
GO

-- Store customer blocking expiration.
ALTER TABLE dbo.Customer
ADD BlockedUntil DATETIME2(7) NULL;
GO

-- Extend idempotency records.
ALTER TABLE dbo.IdempotencyRecord
ADD CustomerID INT NULL,
    Operation VARCHAR(50) NULL,
    RequestFingerprint VARCHAR(64) NULL;
GO

-- Backfill existing records.
UPDATE ir
SET
    ir.CustomerID = p.CustomerID,
    ir.Operation = 'INITIATE_PAYMENT',
    ir.RequestFingerprint = CONCAT('LEGACY-', ir.RecordID)
FROM dbo.IdempotencyRecord ir
INNER JOIN dbo.Payment p
    ON p.PaymentID = ir.PaymentID;
GO

ALTER TABLE dbo.IdempotencyRecord
ALTER COLUMN CustomerID INT NOT NULL;
GO

ALTER TABLE dbo.IdempotencyRecord
ALTER COLUMN Operation VARCHAR(50) NOT NULL;
GO

ALTER TABLE dbo.IdempotencyRecord
ALTER COLUMN RequestFingerprint VARCHAR(64) NOT NULL;
GO

ALTER TABLE dbo.IdempotencyRecord
ADD CONSTRAINT FK_Idempotency_Customer
FOREIGN KEY (CustomerID)
REFERENCES dbo.Customer(CustomerID);
GO

-- Remove the old unique constraint on IdempotencyKey alone.
DECLARE @ConstraintName NVARCHAR(128);

SELECT @ConstraintName = kc.name
FROM sys.key_constraints kc
INNER JOIN sys.index_columns ic
    ON ic.object_id = kc.parent_object_id
    AND ic.index_id = kc.unique_index_id
INNER JOIN sys.columns c
    ON c.object_id = ic.object_id
    AND c.column_id = ic.column_id
WHERE kc.parent_object_id = OBJECT_ID('dbo.IdempotencyRecord')
  AND kc.type = 'UQ'
GROUP BY kc.name
HAVING COUNT(*) = 1
   AND MAX(c.name) = 'IdempotencyKey';

IF @ConstraintName IS NOT NULL
BEGIN
    DECLARE @DropSql NVARCHAR(400) =
        N'ALTER TABLE dbo.IdempotencyRecord DROP CONSTRAINT ' + QUOTENAME(@ConstraintName);
    EXEC sp_executesql @DropSql;
END;
GO

CREATE UNIQUE INDEX UX_Idempotency_Scope
ON dbo.IdempotencyRecord(CustomerID, Operation, IdempotencyKey);
GO

-- Payment status history.
CREATE TABLE dbo.PaymentStatusHistory (
    HistoryID BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    PaymentID INT NOT NULL,
    PreviousStatus VARCHAR(20) NULL,
    NewStatus VARCHAR(20) NOT NULL,
    ChangedAt DATETIME2(7) NOT NULL
        CONSTRAINT DF_PaymentHistory_ChangedAt DEFAULT SYSUTCDATETIME(),
    Reason NVARCHAR(300) NULL,

    CONSTRAINT FK_PaymentHistory_Payment
        FOREIGN KEY (PaymentID)
        REFERENCES dbo.Payment(PaymentID)
);
GO

CREATE INDEX IX_PaymentHistory_PaymentID_ChangedAt
ON dbo.PaymentStatusHistory(PaymentID, ChangedAt);
GO

-- Scheduled retries and unknown-payment reconciliation.
CREATE TABLE dbo.RetrySchedule (
    RetryID BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    PaymentID INT NOT NULL,
    AttemptNumber INT NOT NULL,
    NextRetryAt DATETIME2(7) NOT NULL,
    CreatedAt DATETIME2(7) NOT NULL
        CONSTRAINT DF_RetrySchedule_CreatedAt DEFAULT SYSUTCDATETIME(),

    CONSTRAINT FK_RetrySchedule_Payment
        FOREIGN KEY (PaymentID)
        REFERENCES dbo.Payment(PaymentID),

    CONSTRAINT UQ_RetrySchedule_Payment_Attempt
        UNIQUE (PaymentID, AttemptNumber),

    CONSTRAINT CK_RetrySchedule_Attempt
        CHECK (AttemptNumber BETWEEN 1 AND 3)
);
GO

CREATE INDEX IX_RetrySchedule_NextRetryAt
ON dbo.RetrySchedule(NextRetryAt);
GO