IF OBJECT_ID('dbo.NotificationEventInbox', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.NotificationEventInbox (
        EventID     BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_NotificationEventInbox PRIMARY KEY,
        PaymentID   BIGINT NOT NULL,
        Status      NVARCHAR(30) NOT NULL,
        ReceivedAt  DATETIME2 NOT NULL CONSTRAINT DF_NotificationEventInbox_ReceivedAt DEFAULT SYSUTCDATETIME(),
        CONSTRAINT UQ_NotificationEventInbox_Payment_Status UNIQUE (PaymentID, Status)
    );
END;
GO