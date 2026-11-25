/****** Object:  Table [dbo].[Agent] ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Agent](
	[AgentID] [int] IDENTITY(1,1) NOT NULL,
	[TerminalID] [varchar](50) NOT NULL,
	[Name] [nvarchar](100) NOT NULL,
	[Phone] [varchar](20) NOT NULL,
	[Active] [bit] NOT NULL,
PRIMARY KEY CLUSTERED ([AgentID] ASC)
)
GO
/****** Object:  Table [dbo].[AuditLog] ******/
CREATE TABLE [dbo].[AuditLog](
	[LogID] [int] IDENTITY(1,1) NOT NULL,
	[PaymentID] [int] NULL,
	[CustomerID] [int] NULL,
	[Action] [nvarchar](100) NOT NULL,
	[PerformedBy] [nvarchar](100) NOT NULL,
	[Timestamp] [datetime2](7) NOT NULL,
	[Reason] [nvarchar](300) NULL,
PRIMARY KEY CLUSTERED ([LogID] ASC)
)
GO
/****** Object:  Table [dbo].[Biller] ******/
CREATE TABLE [dbo].[Biller](
	[BillerID] [int] IDENTITY(1,1) NOT NULL,
	[Name] [nvarchar](100) NOT NULL,
	[Type] [varchar](30) NOT NULL,
	[Protocol] [varchar](50) NOT NULL,
	[Active] [bit] NOT NULL,
PRIMARY KEY CLUSTERED ([BillerID] ASC)
)
GO
/****** Object:  Table [dbo].[BillInquiry] ******/
CREATE TABLE [dbo].[BillInquiry](
	[InquiryID] [int] IDENTITY(1,1) NOT NULL,
	[CustomerID] [int] NOT NULL,
	[ServiceID] [int] NOT NULL,
	[CustomerInput] [nvarchar](200) NOT NULL,
	[BillAmount] [decimal](18, 2) NOT NULL,
	[Fee] [decimal](18, 2) NOT NULL,
	[TotalAmount] [decimal](18, 2) NOT NULL,
	[Status] [varchar](20) NOT NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[PaymentID] [int] NULL,
PRIMARY KEY CLUSTERED ([InquiryID] ASC),
UNIQUE NONCLUSTERED ([PaymentID] ASC)
)
GO
/****** Object:  Table [dbo].[Commission] ******/
CREATE TABLE [dbo].[Commission](
	[CommissionID] [int] IDENTITY(1,1) NOT NULL,
	[PaymentID] [int] NOT NULL,
	[AgentID] [int] NOT NULL,
	[Amount] [decimal](18, 2) NOT NULL,
	[Status] [varchar](20) NOT NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED ([CommissionID] ASC),
UNIQUE NONCLUSTERED ([PaymentID] ASC)
)
GO
/****** Object:  Table [dbo].[Customer] ******/
CREATE TABLE [dbo].[Customer](
	[CustomerID] [int] IDENTITY(1,1) NOT NULL,
	[Name] [nvarchar](100) NOT NULL,
	[Phone] [varchar](20) NOT NULL,
	[VerificationLevel] [varchar](20) NOT NULL,
	[Blocked] [bit] NOT NULL,
PRIMARY KEY CLUSTERED ([CustomerID] ASC)
)
GO
/****** Object:  Table [dbo].[FeePolicy] ******/
CREATE TABLE [dbo].[FeePolicy](
	[PolicyID] [int] IDENTITY(1,1) NOT NULL,
	[ServiceID] [int] NOT NULL,
	[FeeType] [varchar](20) NOT NULL,
	[FeeValue] [decimal](18, 4) NOT NULL,
	[MinimumFee] [decimal](18, 2) NOT NULL,
	[ThresholdAmount] [decimal](18, 2) NULL,
	[AboveThresholdFee] [decimal](18, 2) NULL,
	[PromotionStart] [datetime2](7) NULL,
	[PromotionEnd] [datetime2](7) NULL,
	[Active] [bit] NOT NULL,
PRIMARY KEY CLUSTERED ([PolicyID] ASC)
)
GO
/****** Object:  Table [dbo].[FraudCheck] ******/
CREATE TABLE [dbo].[FraudCheck](
	[CheckID] [int] IDENTITY(1,1) NOT NULL,
	[CustomerID] [int] NOT NULL,
	[PaymentID] [int] NULL,
	[CheckType] [varchar](50) NOT NULL,
	[Result] [varchar](20) NOT NULL,
	[Reason] [nvarchar](300) NULL,
	[CheckedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED ([CheckID] ASC)
)
GO
/****** Object:  Table [dbo].[IdempotencyRecord] ******/
CREATE TABLE [dbo].[IdempotencyRecord](
	[RecordID] [int] IDENTITY(1,1) NOT NULL,
	[IdempotencyKey] [varchar](150) NOT NULL,
	[PaymentID] [int] NOT NULL,
	[Response] [nvarchar](max) NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED ([RecordID] ASC),
UNIQUE NONCLUSTERED ([PaymentID] ASC),
UNIQUE NONCLUSTERED ([IdempotencyKey] ASC)
)
GO
/****** Object:  Table [dbo].[Notification] ******/
CREATE TABLE [dbo].[Notification](
	[NotificationID] [int] IDENTITY(1,1) NOT NULL,
	[PaymentID] [int] NOT NULL,
	[Message] [nvarchar](500) NOT NULL,
	[Channel] [varchar](20) NOT NULL,
	[Status] [varchar](20) NOT NULL,
PRIMARY KEY CLUSTERED ([NotificationID] ASC)
)
GO
/****** Object:  Table [dbo].[NotificationAttempt] ******/
CREATE TABLE [dbo].[NotificationAttempt](
	[AttemptID] [int] IDENTITY(1,1) NOT NULL,
	[NotificationID] [int] NOT NULL,
	[AttemptNumber] [int] NOT NULL,
	[Status] [varchar](20) NOT NULL,
	[AttemptedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED ([AttemptID] ASC),
 CONSTRAINT [UQ_Notification_Attempt] UNIQUE NONCLUSTERED ([NotificationID] ASC, [AttemptNumber] ASC)
)
GO
/****** Object:  Table [dbo].[Payment] ******/
CREATE TABLE [dbo].[Payment](
	[PaymentID] [int] IDENTITY(1,1) NOT NULL,
	[CustomerID] [int] NOT NULL,
	[AgentID] [int] NULL,
	[ServiceID] [int] NOT NULL,
	[Channel] [varchar](20) NOT NULL,
	[Amount] [decimal](18, 2) NOT NULL,
	[Fee] [decimal](18, 2) NOT NULL,
	[TotalAmount] [decimal](18, 2) NOT NULL,
	[Status] [varchar](20) NOT NULL,
	[Reference] [varchar](100) NOT NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED ([PaymentID] ASC),
UNIQUE NONCLUSTERED ([Reference] ASC)
)
GO
/****** Object:  Table [dbo].[ReconciliationReport] ******/
CREATE TABLE [dbo].[ReconciliationReport](
	[ReportID] [int] IDENTITY(1,1) NOT NULL,
	[BillerID] [int] NOT NULL,
	[ReportDate] [date] NOT NULL,
	[Status] [varchar](20) NOT NULL,
	[GeneratedAt] [datetime2](7) NOT NULL,
PRIMARY KEY CLUSTERED ([ReportID] ASC)
)
GO
/****** Object:  Table [dbo].[Service] ******/
CREATE TABLE [dbo].[Service](
	[ServiceID] [int] IDENTITY(1,1) NOT NULL,
	[BillerID] [int] NOT NULL,
	[Name] [nvarchar](100) NOT NULL,
	[MinAmount] [decimal](18, 2) NOT NULL,
	[MaxAmount] [decimal](18, 2) NOT NULL,
	[Active] [bit] NOT NULL,
PRIMARY KEY CLUSTERED ([ServiceID] ASC)
)
GO
/****** Object:  Table [dbo].[ServiceInputField] ******/
CREATE TABLE [dbo].[ServiceInputField](
	[FieldID] [int] IDENTITY(1,1) NOT NULL,
	[ServiceID] [int] NOT NULL,
	[FieldName] [varchar](100) NOT NULL,
	[DisplayLabel] [nvarchar](100) NOT NULL,
	[DataType] [varchar](30) NOT NULL,
	[IsRequired] [bit] NOT NULL,
PRIMARY KEY CLUSTERED ([FieldID] ASC)
)
GO
/****** Object:  Table [dbo].[SettlementRecord] ******/
CREATE TABLE [dbo].[SettlementRecord](
	[RecordID] [int] IDENTITY(1,1) NOT NULL,
	[ReportID] [int] NOT NULL,
	[PaymentID] [int] NULL,
	[BillerReference] [varchar](100) NOT NULL,
	[Amount] [decimal](18, 2) NOT NULL,
	[SettlementStatus] [varchar](20) NOT NULL,
PRIMARY KEY CLUSTERED ([RecordID] ASC),
 CONSTRAINT [UQ_Settlement_BillerReference] UNIQUE NONCLUSTERED ([ReportID] ASC, [BillerReference] ASC)
)
GO
/****** Object:  Table [dbo].[Wallet] ******/
CREATE TABLE [dbo].[Wallet](
	[WalletID] [int] IDENTITY(1,1) NOT NULL,
	[CustomerID] [int] NULL,
	[AgentID] [int] NULL,
	[AvailableBalance] [decimal](18, 2) NOT NULL,
	[HeldBalance] [decimal](18, 2) NOT NULL,
	[Currency] [char](3) NOT NULL,
PRIMARY KEY CLUSTERED ([WalletID] ASC)
)
GO
/****** Object:  Table [dbo].[WalletHold] ******/
CREATE TABLE [dbo].[WalletHold](
	[HoldID] [int] IDENTITY(1,1) NOT NULL,
	[WalletID] [int] NOT NULL,
	[PaymentID] [int] NOT NULL,
	[Amount] [decimal](18, 2) NOT NULL,
	[Status] [varchar](20) NOT NULL,
	[CreatedAt] [datetime2](7) NOT NULL,
	[ReleasedAt] [datetime2](7) NULL,
PRIMARY KEY CLUSTERED ([HoldID] ASC),
UNIQUE NONCLUSTERED ([PaymentID] ASC)
)
GO
/****** Indexes ******/
CREATE NONCLUSTERED INDEX [IX_BillInquiry_CustomerID] ON [dbo].[BillInquiry]([CustomerID] ASC)
GO
CREATE NONCLUSTERED INDEX [IX_FraudCheck_CustomerID] ON [dbo].[FraudCheck]([CustomerID] ASC)
GO
CREATE NONCLUSTERED INDEX [IX_Notification_PaymentID] ON [dbo].[Notification]([PaymentID] ASC)
GO
CREATE NONCLUSTERED INDEX [IX_Payment_AgentID] ON [dbo].[Payment]([AgentID] ASC)
GO
CREATE NONCLUSTERED INDEX [IX_Payment_CreatedAt] ON [dbo].[Payment]([CreatedAt] ASC)
GO
CREATE NONCLUSTERED INDEX [IX_Payment_CustomerID] ON [dbo].[Payment]([CustomerID] ASC)
GO
CREATE NONCLUSTERED INDEX [IX_Payment_Status] ON [dbo].[Payment]([Status] ASC)
GO
CREATE NONCLUSTERED INDEX [IX_Wallet_AgentID] ON [dbo].[Wallet]([AgentID] ASC) WHERE ([AgentID] IS NOT NULL)
GO
CREATE NONCLUSTERED INDEX [IX_Wallet_CustomerID] ON [dbo].[Wallet]([CustomerID] ASC) WHERE ([CustomerID] IS NOT NULL)
GO
CREATE UNIQUE NONCLUSTERED INDEX [UX_Wallet_Agent] ON [dbo].[Wallet]([AgentID] ASC) WHERE ([AgentID] IS NOT NULL)
GO
CREATE UNIQUE NONCLUSTERED INDEX [UX_Wallet_Customer] ON [dbo].[Wallet]([CustomerID] ASC) WHERE ([CustomerID] IS NOT NULL)
GO
/****** Defaults ******/
ALTER TABLE [dbo].[Agent] ADD DEFAULT ((1)) FOR [Active]
GO
ALTER TABLE [dbo].[AuditLog] ADD DEFAULT (sysdatetime()) FOR [Timestamp]
GO
ALTER TABLE [dbo].[Biller] ADD DEFAULT ((1)) FOR [Active]
GO
ALTER TABLE [dbo].[BillInquiry] ADD DEFAULT (sysdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Commission] ADD DEFAULT ('Pending') FOR [Status]
GO
ALTER TABLE [dbo].[Commission] ADD DEFAULT (sysdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Customer] ADD DEFAULT ('Basic') FOR [VerificationLevel]
GO
ALTER TABLE [dbo].[Customer] ADD DEFAULT ((0)) FOR [Blocked]
GO
ALTER TABLE [dbo].[FeePolicy] ADD DEFAULT ((0)) FOR [FeeValue]
GO
ALTER TABLE [dbo].[FeePolicy] ADD DEFAULT ((0)) FOR [MinimumFee]
GO
ALTER TABLE [dbo].[FeePolicy] ADD DEFAULT ((1)) FOR [Active]
GO
ALTER TABLE [dbo].[FraudCheck] ADD DEFAULT (sysdatetime()) FOR [CheckedAt]
GO
ALTER TABLE [dbo].[IdempotencyRecord] ADD DEFAULT (sysdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[Notification] ADD DEFAULT ('Pending') FOR [Status]
GO
ALTER TABLE [dbo].[NotificationAttempt] ADD DEFAULT (sysdatetime()) FOR [AttemptedAt]
GO
ALTER TABLE [dbo].[Payment] ADD DEFAULT ('Initiated') FOR [Status]
GO
ALTER TABLE [dbo].[Payment] ADD DEFAULT (sysdatetime()) FOR [CreatedAt]
GO
ALTER TABLE [dbo].[ReconciliationReport] ADD DEFAULT ('Pending') FOR [Status]
GO
ALTER TABLE [dbo].[ReconciliationReport] ADD DEFAULT (sysdatetime()) FOR [GeneratedAt]
GO
ALTER TABLE [dbo].[Service] ADD DEFAULT ((1)) FOR [Active]
GO
ALTER TABLE [dbo].[ServiceInputField] ADD DEFAULT ((1)) FOR [IsRequired]
GO
ALTER TABLE [dbo].[Wallet] ADD DEFAULT ((0)) FOR [AvailableBalance]
GO
ALTER TABLE [dbo].[Wallet] ADD DEFAULT ((0)) FOR [HeldBalance]
GO
ALTER TABLE [dbo].[Wallet] ADD DEFAULT ('EGP') FOR [Currency]
GO
ALTER TABLE [dbo].[WalletHold] ADD DEFAULT ('Held') FOR [Status]
GO
ALTER TABLE [dbo].[WalletHold] ADD DEFAULT (sysdatetime()) FOR [CreatedAt]
GO
/****** Foreign keys ******/
ALTER TABLE [dbo].[AuditLog] ADD CONSTRAINT [FK_AuditLog_Customer] FOREIGN KEY([CustomerID]) REFERENCES [dbo].[Customer] ([CustomerID])
GO
ALTER TABLE [dbo].[AuditLog] ADD CONSTRAINT [FK_AuditLog_Payment] FOREIGN KEY([PaymentID]) REFERENCES [dbo].[Payment] ([PaymentID])
GO
ALTER TABLE [dbo].[BillInquiry] ADD CONSTRAINT [FK_Inquiry_Customer] FOREIGN KEY([CustomerID]) REFERENCES [dbo].[Customer] ([CustomerID])
GO
ALTER TABLE [dbo].[BillInquiry] ADD CONSTRAINT [FK_Inquiry_Payment] FOREIGN KEY([PaymentID]) REFERENCES [dbo].[Payment] ([PaymentID])
GO
ALTER TABLE [dbo].[BillInquiry] ADD CONSTRAINT [FK_Inquiry_Service] FOREIGN KEY([ServiceID]) REFERENCES [dbo].[Service] ([ServiceID])
GO
ALTER TABLE [dbo].[Commission] ADD CONSTRAINT [FK_Commission_Agent] FOREIGN KEY([AgentID]) REFERENCES [dbo].[Agent] ([AgentID])
GO
ALTER TABLE [dbo].[Commission] ADD CONSTRAINT [FK_Commission_Payment] FOREIGN KEY([PaymentID]) REFERENCES [dbo].[Payment] ([PaymentID])
GO
ALTER TABLE [dbo].[FeePolicy] ADD CONSTRAINT [FK_FeePolicy_Service] FOREIGN KEY([ServiceID]) REFERENCES [dbo].[Service] ([ServiceID])
GO
ALTER TABLE [dbo].[FraudCheck] ADD CONSTRAINT [FK_FraudCheck_Customer] FOREIGN KEY([CustomerID]) REFERENCES [dbo].[Customer] ([CustomerID])
GO
ALTER TABLE [dbo].[FraudCheck] ADD CONSTRAINT [FK_FraudCheck_Payment] FOREIGN KEY([PaymentID]) REFERENCES [dbo].[Payment] ([PaymentID])
GO
ALTER TABLE [dbo].[IdempotencyRecord] ADD CONSTRAINT [FK_Idempotency_Payment] FOREIGN KEY([PaymentID]) REFERENCES [dbo].[Payment] ([PaymentID])
GO
ALTER TABLE [dbo].[Notification] ADD CONSTRAINT [FK_Notification_Payment] FOREIGN KEY([PaymentID]) REFERENCES [dbo].[Payment] ([PaymentID])
GO
ALTER TABLE [dbo].[NotificationAttempt] ADD CONSTRAINT [FK_Attempt_Notification] FOREIGN KEY([NotificationID]) REFERENCES [dbo].[Notification] ([NotificationID])
GO
ALTER TABLE [dbo].[Payment] ADD CONSTRAINT [FK_Payment_Agent] FOREIGN KEY([AgentID]) REFERENCES [dbo].[Agent] ([AgentID])
GO
ALTER TABLE [dbo].[Payment] ADD CONSTRAINT [FK_Payment_Customer] FOREIGN KEY([CustomerID]) REFERENCES [dbo].[Customer] ([CustomerID])
GO
ALTER TABLE [dbo].[Payment] ADD CONSTRAINT [FK_Payment_Service] FOREIGN KEY([ServiceID]) REFERENCES [dbo].[Service] ([ServiceID])
GO
ALTER TABLE [dbo].[ReconciliationReport] ADD CONSTRAINT [FK_Report_Biller] FOREIGN KEY([BillerID]) REFERENCES [dbo].[Biller] ([BillerID])
GO
ALTER TABLE [dbo].[Service] ADD CONSTRAINT [FK_Service_Biller] FOREIGN KEY([BillerID]) REFERENCES [dbo].[Biller] ([BillerID])
GO
ALTER TABLE [dbo].[ServiceInputField] ADD CONSTRAINT [FK_InputField_Service] FOREIGN KEY([ServiceID]) REFERENCES [dbo].[Service] ([ServiceID])
GO
ALTER TABLE [dbo].[SettlementRecord] ADD CONSTRAINT [FK_Settlement_Payment] FOREIGN KEY([PaymentID]) REFERENCES [dbo].[Payment] ([PaymentID])
GO
ALTER TABLE [dbo].[SettlementRecord] ADD CONSTRAINT [FK_Settlement_Report] FOREIGN KEY([ReportID]) REFERENCES [dbo].[ReconciliationReport] ([ReportID])
GO
ALTER TABLE [dbo].[Wallet] ADD CONSTRAINT [FK_Wallet_Agent] FOREIGN KEY([AgentID]) REFERENCES [dbo].[Agent] ([AgentID])
GO
ALTER TABLE [dbo].[Wallet] ADD CONSTRAINT [FK_Wallet_Customer] FOREIGN KEY([CustomerID]) REFERENCES [dbo].[Customer] ([CustomerID])
GO
ALTER TABLE [dbo].[WalletHold] ADD CONSTRAINT [FK_Hold_Payment] FOREIGN KEY([PaymentID]) REFERENCES [dbo].[Payment] ([PaymentID])
GO
ALTER TABLE [dbo].[WalletHold] ADD CONSTRAINT [FK_Hold_Wallet] FOREIGN KEY([WalletID]) REFERENCES [dbo].[Wallet] ([WalletID])
GO
/****** Check constraints ******/
ALTER TABLE [dbo].[BillInquiry] ADD CONSTRAINT [CK_Inquiry_Amounts] CHECK (([BillAmount]>=(0) AND [Fee]>=(0) AND [TotalAmount]=([BillAmount]+[Fee])))
GO
ALTER TABLE [dbo].[Commission] ADD CONSTRAINT [CK_Commission_Amount] CHECK (([Amount]>=(0)))
GO
ALTER TABLE [dbo].[Commission] ADD CONSTRAINT [CK_Commission_Status] CHECK (([Status]='Cancelled' OR [Status]='Credited' OR [Status]='Pending'))
GO
ALTER TABLE [dbo].[Customer] ADD CONSTRAINT [CK_Customer_VerificationLevel] CHECK (([VerificationLevel]='Verified' OR [VerificationLevel]='Basic'))
GO
ALTER TABLE [dbo].[FeePolicy] ADD CONSTRAINT [CK_FeePolicy_Promotion] CHECK (([PromotionStart] IS NULL OR [PromotionEnd] IS NULL OR [PromotionEnd]>[PromotionStart]))
GO
ALTER TABLE [dbo].[FeePolicy] ADD CONSTRAINT [CK_FeePolicy_Type] CHECK (([FeeType]='Tiered' OR [FeeType]='Percentage' OR [FeeType]='Fixed'))
GO
ALTER TABLE [dbo].[FeePolicy] ADD CONSTRAINT [CK_FeePolicy_Values] CHECK (([FeeValue]>=(0) AND [MinimumFee]>=(0)))
GO
ALTER TABLE [dbo].[FraudCheck] ADD CONSTRAINT [CK_FraudCheck_Result] CHECK (([Result]='Blocked' OR [Result]='Failed' OR [Result]='Passed'))
GO
ALTER TABLE [dbo].[Notification] ADD CONSTRAINT [CK_Notification_Channel] CHECK (([Channel]='Email' OR [Channel]='Push' OR [Channel]='SMS'))
GO
ALTER TABLE [dbo].[Notification] ADD CONSTRAINT [CK_Notification_Status] CHECK (([Status]='Undelivered' OR [Status]='Failed' OR [Status]='Sent' OR [Status]='Pending'))
GO
ALTER TABLE [dbo].[NotificationAttempt] ADD CONSTRAINT [CK_Attempt_Number] CHECK (([AttemptNumber]>(0)))
GO
ALTER TABLE [dbo].[Payment] ADD CONSTRAINT [CK_Payment_Amounts] CHECK (([Amount]>(0) AND [Fee]>=(0) AND [TotalAmount]=([Amount]+[Fee])))
GO
ALTER TABLE [dbo].[Payment] ADD CONSTRAINT [CK_Payment_Status] CHECK (([Status]='Refunded' OR [Status]='Rejected' OR [Status]='Unknown' OR [Status]='Failed' OR [Status]='Completed' OR [Status]='SentToBiller' OR [Status]='FundsHeld' OR [Status]='Initiated'))
GO
ALTER TABLE [dbo].[ReconciliationReport] ADD CONSTRAINT [CK_Report_Status] CHECK (([Status]='Failed' OR [Status]='Mismatch' OR [Status]='Matched' OR [Status]='Pending'))
GO
ALTER TABLE [dbo].[Service] ADD CONSTRAINT [CK_Service_Amounts] CHECK (([MinAmount]>=(0) AND [MaxAmount]>=[MinAmount]))
GO
ALTER TABLE [dbo].[SettlementRecord] ADD CONSTRAINT [CK_Settlement_Amount] CHECK (([Amount]>=(0)))
GO
ALTER TABLE [dbo].[SettlementRecord] ADD CONSTRAINT [CK_Settlement_Status] CHECK (([SettlementStatus]='Unmatched' OR [SettlementStatus]='AmountMismatch' OR [SettlementStatus]='Missing' OR [SettlementStatus]='Matched'))
GO
ALTER TABLE [dbo].[Wallet] ADD CONSTRAINT [CK_Wallet_Balances] CHECK (([AvailableBalance]>=(0) AND [HeldBalance]>=(0)))
GO
ALTER TABLE [dbo].[Wallet] ADD CONSTRAINT [CK_Wallet_Owner] CHECK (([CustomerID] IS NOT NULL AND [AgentID] IS NULL OR [CustomerID] IS NULL AND [AgentID] IS NOT NULL))
GO
ALTER TABLE [dbo].[WalletHold] ADD CONSTRAINT [CK_Hold_Amount] CHECK (([Amount]>(0)))
GO
ALTER TABLE [dbo].[WalletHold] ADD CONSTRAINT [CK_Hold_Status] CHECK (([Status]='Released' OR [Status]='Committed' OR [Status]='Held'))
GO