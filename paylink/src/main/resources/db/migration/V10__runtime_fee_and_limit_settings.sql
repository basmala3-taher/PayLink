IF OBJECT_ID('dbo.SystemSetting','U') IS NULL
BEGIN
 CREATE TABLE dbo.SystemSetting(
  SettingKey varchar(80) NOT NULL PRIMARY KEY,
  SettingValue nvarchar(200) NOT NULL,
  UpdatedAt datetime2(7) NOT NULL CONSTRAINT DF_SystemSetting_UpdatedAt DEFAULT SYSUTCDATETIME(),
  UpdatedBy varchar(80) NOT NULL
 );
END;
MERGE dbo.SystemSetting AS target
USING (VALUES
 ('fee.utility-fixed','2.50'),('fee.mobile-rate','0.015'),('fee.mobile-minimum','1.00'),
 ('fee.internet-up-to-200','2.00'),('fee.internet-above-200','4.00'),
 ('fee.promotion-biller',''),('fee.promotion-start','2000-01-01'),('fee.promotion-end','2000-01-01'),
 ('limit.minimum-amount','5.00'),('limit.maximum-amount','10000.00'),
 ('limit.basic-daily','5000.00'),('limit.verified-daily','30000.00')
) AS source(SettingKey,SettingValue)
ON target.SettingKey=source.SettingKey
WHEN NOT MATCHED THEN INSERT(SettingKey,SettingValue,UpdatedBy) VALUES(source.SettingKey,source.SettingValue,'SYSTEM');
GO
