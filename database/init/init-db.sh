
#!/bin/bash
set -e

echo "Waiting for SQL Server..."

until /opt/mssql-tools18/bin/sqlcmd \
  -S db -U sa -P "$DB_PASSWORD" -C -Q "SELECT 1" \
  > /dev/null 2>&1
do
  sleep 5
done

echo "SQL Server is ready."

echo "Checking PayLinkDB..."

DB_EXISTS=$(/opt/mssql-tools18/bin/sqlcmd \
  -S db -U sa -P "$DB_PASSWORD" -C \
  -h -1 -W -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM sys.databases WHERE name = 'PayLinkDB'")

if [ "$DB_EXISTS" -eq 0 ]; then
  echo "Creating PayLinkDB schema..."
  /opt/mssql-tools18/bin/sqlcmd \
    -S db -U sa -P "$DB_PASSWORD" -C \
    -i /scripts/Schema.sql
else
  echo "PayLinkDB already exists. Skipping initialization."
fi

echo "Database initialization finished."
