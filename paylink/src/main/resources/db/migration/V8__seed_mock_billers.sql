IF NOT EXISTS (SELECT 1 FROM Biller WHERE Name='ELECTROCO')
    INSERT INTO Biller(Name,Type,Protocol,Active) VALUES('ELECTROCO','ELECTRICITY','REST/JSON',1);
IF NOT EXISTS (SELECT 1 FROM Biller WHERE Name='AQUACO')
    INSERT INTO Biller(Name,Type,Protocol,Active) VALUES('AQUACO','WATER','SOAP/XML',1);
IF NOT EXISTS (SELECT 1 FROM Biller WHERE Name='TOPUPNET')
    INSERT INTO Biller(Name,Type,Protocol,Active) VALUES('TOPUPNET','MOBILE','REST/JSON/CALLBACK',1);

DECLARE @ElectroCo INT=(SELECT BillerID FROM Biller WHERE Name='ELECTROCO');
DECLARE @AquaCo INT=(SELECT BillerID FROM Biller WHERE Name='AQUACO');
DECLARE @TopUpNet INT=(SELECT BillerID FROM Biller WHERE Name='TOPUPNET');
IF NOT EXISTS (SELECT 1 FROM [Service] WHERE BillerID=@ElectroCo AND Name='ELECTRICITY')
    INSERT INTO [Service](BillerID,Name,MinAmount,MaxAmount,Active) VALUES(@ElectroCo,'ELECTRICITY',5.00,10000.00,1);
IF NOT EXISTS (SELECT 1 FROM [Service] WHERE BillerID=@AquaCo AND Name='WATER')
    INSERT INTO [Service](BillerID,Name,MinAmount,MaxAmount,Active) VALUES(@AquaCo,'WATER',5.00,10000.00,1);
IF NOT EXISTS (SELECT 1 FROM [Service] WHERE BillerID=@TopUpNet AND Name='MOBILE_TOPUP')
    INSERT INTO [Service](BillerID,Name,MinAmount,MaxAmount,Active) VALUES(@TopUpNet,'MOBILE_TOPUP',5.00,10000.00,1);

DECLARE @Electricity INT=(SELECT ServiceID FROM [Service] WHERE BillerID=@ElectroCo AND Name='ELECTRICITY');
DECLARE @Water INT=(SELECT ServiceID FROM [Service] WHERE BillerID=@AquaCo AND Name='WATER');
DECLARE @Mobile INT=(SELECT ServiceID FROM [Service] WHERE BillerID=@TopUpNet AND Name='MOBILE_TOPUP');
IF NOT EXISTS (SELECT 1 FROM ServiceInputField WHERE ServiceID=@Electricity)
    INSERT INTO ServiceInputField(ServiceID,FieldName,DisplayLabel,DataType,IsRequired) VALUES(@Electricity,'meterNumber','Meter Number','STRING',1);
IF NOT EXISTS (SELECT 1 FROM ServiceInputField WHERE ServiceID=@Water)
    INSERT INTO ServiceInputField(ServiceID,FieldName,DisplayLabel,DataType,IsRequired) VALUES(@Water,'accountNumber','Water Account Number','STRING',1);
IF NOT EXISTS (SELECT 1 FROM ServiceInputField WHERE ServiceID=@Mobile)
    INSERT INTO ServiceInputField(ServiceID,FieldName,DisplayLabel,DataType,IsRequired) VALUES(@Mobile,'phoneNumber','Mobile Number','STRING',1);
