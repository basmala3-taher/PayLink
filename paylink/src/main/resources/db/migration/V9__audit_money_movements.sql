/* Record every wallet-ledger mutation as an audit event. The trigger is set-based
   so bulk inserts are covered as well as application service writes. */
CREATE OR ALTER TRIGGER dbo.TR_WalletLedgerEntry_Audit
ON dbo.WalletLedgerEntry
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO dbo.AuditLog (PaymentID, CustomerID, Action, PerformedBy, [Timestamp], Reason)
    SELECT
        p.PaymentID,
        w.CustomerID,
        CONCAT('WALLET_', UPPER(i.EntryType)),
        'SYSTEM',
        i.CreatedAt,
        COALESCE(i.Reason, CONCAT('Reference: ', i.Reference))
    FROM inserted i
    INNER JOIN dbo.Wallet w ON w.WalletID = i.WalletID
    LEFT JOIN dbo.Payment p ON p.Reference = i.Reference;
END;
GO

CREATE INDEX IX_AuditLog_Customer_Timestamp
    ON dbo.AuditLog(CustomerID, [Timestamp] DESC);
GO
CREATE INDEX IX_AuditLog_Payment_Timestamp
    ON dbo.AuditLog(PaymentID, [Timestamp] DESC)
    WHERE PaymentID IS NOT NULL;
GO
