-- BillInquiry.PaymentID is NULL until the customer pays. SQL Server treats NULL as a value in
-- a UNIQUE constraint, so only ONE inquiry could ever exist without a payment.
-- Replace the constraint with a filtered unique index: PaymentID must be unique only when it is set.
DECLARE @ConstraintName sysname = (
    SELECT kc.name
    FROM sys.key_constraints kc
    WHERE kc.parent_object_id = OBJECT_ID('dbo.BillInquiry')
      AND kc.type = 'UQ');

IF @ConstraintName IS NOT NULL
BEGIN
    DECLARE @DropSql NVARCHAR(400) =
        N'ALTER TABLE dbo.BillInquiry DROP CONSTRAINT ' + QUOTENAME(@ConstraintName);
    EXEC sp_executesql @DropSql;
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes
               WHERE name = 'UX_BillInquiry_PaymentID'
                 AND object_id = OBJECT_ID('dbo.BillInquiry'))
BEGIN
    CREATE UNIQUE NONCLUSTERED INDEX UX_BillInquiry_PaymentID
        ON dbo.BillInquiry (PaymentID)
        WHERE PaymentID IS NOT NULL;
END;
GO
