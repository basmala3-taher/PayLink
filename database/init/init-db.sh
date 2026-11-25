#!/bin/bash
set -e

echo "Waiting for SQL Server..."
until /opt/mssql-tools18/bin/sqlcmd -S db -U sa -P "$DB_PASSWORD" -C -Q "SELECT 1" > /dev/null 2>&1
do
  sleep 5
done

echo "Creating PayLinkDB if missing..."
/opt/mssql-tools18/bin/sqlcmd -S db -U sa -P "$DB_PASSWORD" -C -Q "IF DB_ID('PayLinkDB') IS NULL CREATE DATABASE PayLinkDB"

echo "Database initialization finished."