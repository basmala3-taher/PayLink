-- Person 2: persist the wallet hold token so asynchronous callbacks/retries
-- can safely confirm or release the same reservation.
ALTER TABLE dbo.Payment ADD HoldReference VARCHAR(100) NULL;
GO
