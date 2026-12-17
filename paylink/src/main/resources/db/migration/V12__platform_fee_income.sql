/* Platform-side ledger: PayLink's own fee income and the commission it pays out.
   One row per payment and entry type, so recording is idempotent. */
CREATE TABLE dbo.PlatformLedgerEntry (
    EntryID   BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    PaymentID INT NOT NULL,
    EntryType VARCHAR(30) NOT NULL,
    Amount    DECIMAL(18,2) NOT NULL,
    Reference VARCHAR(150) NOT NULL,
    Reason    NVARCHAR(300) NULL,
    CreatedAt DATETIME2(7) NOT NULL
        CONSTRAINT DF_PlatformLedger_CreatedAt DEFAULT SYSUTCDATETIME(),
    CONSTRAINT FK_PlatformLedger_Payment FOREIGN KEY (PaymentID) REFERENCES dbo.Payment(PaymentID),
    CONSTRAINT UQ_PlatformLedger_Payment_Type UNIQUE (PaymentID, EntryType),
    CONSTRAINT CK_PlatformLedger_NonZero CHECK (Amount <> 0),
    CONSTRAINT CK_PlatformLedger_Type CHECK (EntryType IN ('FEE_INCOME','COMMISSION_PAYOUT'))
);
GO

CREATE OR ALTER TRIGGER dbo.TR_PlatformLedgerEntry_Audit
ON dbo.PlatformLedgerEntry
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO dbo.AuditLog (PaymentID, CustomerID, Action, PerformedBy, [Timestamp], Reason)
    SELECT
        i.PaymentID,
        p.CustomerID,
        CONCAT('PLATFORM_', UPPER(i.EntryType)),
        'SYSTEM',
        i.CreatedAt,
        COALESCE(i.Reason, CONCAT('Reference: ', i.Reference))
    FROM inserted i
    INNER JOIN dbo.Payment p ON p.PaymentID = i.PaymentID;
END;
GO
