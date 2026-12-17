CREATE TABLE ReconciliationDiscrepancy (
 DiscrepancyID BIGINT IDENTITY(1,1) PRIMARY KEY,
 ReportID INT NOT NULL,
 BillerReference VARCHAR(100) NOT NULL,
 ExpectedPaymentID INT NULL,
 ReportedAmount DECIMAL(18,2) NOT NULL,
 ReportedStatus VARCHAR(20) NOT NULL,
 Reason NVARCHAR(300) NOT NULL,
 CONSTRAINT FK_ReconciliationDiscrepancy_Report FOREIGN KEY (ReportID) REFERENCES ReconciliationReport(ReportID)
);
CREATE INDEX IX_ReconciliationDiscrepancy_Report ON ReconciliationDiscrepancy(ReportID);
