# Verification runbook before submission

Run from the repository root after setting a strong `DB_PASSWORD` in `.env`.

## Java and coverage gate

```bash
cd paylink
mvn clean verify
```

The build must finish successfully. JaCoCo HTML report: `paylink/target/site/jacoco/index.html` (relative to repository root). The configured domain package line coverage gate is 70%.

## Compose stack and bill inquiry

```bash
cd ..
docker compose up -d --build
curl --fail http://localhost:8080/actuator/health
```

Confirm containers `paylink-db`, `paylink-rabbitmq`, `paylink-app`, `electroco`, `aquaco`, and `topupnet` are healthy/running. Confirm RabbitMQ queues `paylink.notifications`, `paylink.reconciliation` and `paylink.events.dead-letter` exist in the management UI at `http://localhost:15672` (local demo credentials are `paylink` / the value of `RABBITMQ_PASSWORD` in `.env`).

Example inquiry body (replace IDs with seeded database IDs):

```json
{
  "customerId": 1,
  "serviceId": 1,
  "billerCode": "ElectroCo",
  "serviceCode": "ELECTRICITY",
  "customerInput": "METER-10001"
}
```

POST to `http://localhost:8080/api/bill-inquiries`. Expected response includes `billAmount`, `fee` and `totalAmount`. Use `AquaCo`/`WATER` to verify XML inquiry. TopUpNet is prepaid; supply the top-up amount in its payment request rather than bill inquiry. Its mock callback is delayed by 60 seconds by default to model an asynchronous provider response; set `TOPUPNET_CALLBACK_DELAY_SECONDS=2` in `.env` for a faster local demonstration.

## Runtime setting check

```bash
curl -X PUT http://localhost:8080/api/admin/settings/fee.utility-fixed \
  -H 'Content-Type: application/json' \
  -d '{"value":"3.00","performedBy":"course-demo-admin"}'
```

Make a fresh electricity inquiry and confirm the fee reflects the changed value. Restore `2.50` after the demonstration. These admin endpoints must be restricted behind a trusted network/API gateway outside the local assignment demo.

## Evidence to save

Save terminal output, JaCoCo report, Compose health output, RabbitMQ queue screenshots, each hard-case test result, and the load-test report. Do not infer test coverage or throughput from a successful compile alone.
