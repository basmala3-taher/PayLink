CREATE TABLE WalletLedgerEntry (
    EntryID BIGINT IDENTITY(1,1) PRIMARY KEY,
    WalletID INT NOT NULL,
    EntryType VARCHAR(30) NOT NULL,
    AvailableDelta DECIMAL(18,2) NOT NULL,
    HeldDelta DECIMAL(18,2) NOT NULL,
    Reference VARCHAR(150) NOT NULL,
    Reason NVARCHAR(300) NULL,
    CreatedAt DATETIME2 NOT NULL DEFAULT SYSUTCDATETIME(),
    CONSTRAINT FK_WalletLedger_Wallet FOREIGN KEY (WalletID) REFERENCES Wallet(WalletID),
    CONSTRAINT UQ_WalletLedger_Ref_Type UNIQUE (WalletID, Reference, EntryType),
    CONSTRAINT CK_WalletLedger_NonZero CHECK (AvailableDelta <> 0 OR HeldDelta <> 0)
);
CREATE INDEX IX_WalletLedger_Wallet ON WalletLedgerEntry(WalletID, EntryID);
