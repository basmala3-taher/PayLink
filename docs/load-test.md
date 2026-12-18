# Load test: 100 payments per second for 60 seconds

Target from the brief (section 3.4): **100 payments/second sustained for 1 minute against the mock billers.**

## Run

```bash
cp .env.example .env
docker compose up -d --build        # wait until http://localhost:8080/actuator/health is UP
k6 run loadtest/payments.js         # install k6 first: https://k6.io/docs/get-started/installation/
```

Options: `-e BASE_URL=http://localhost:8080`, `-e CUSTOMERS=2000`.

What it does: creates 2000 accounts and tops each up with 1000 EGP (setup, not measured), then sends `POST /api/v1/payments` (10 EGP to ElectroCo) at a constant 100 requests/second for 60 seconds. 6000 payments over 2000 accounts is 3 per account, under the velocity rule (5 per 60 s), so any rejection is a real failure. Thresholds in the script: error rate under 1%, p95 under 1 s, p99 under 2 s, no dropped iterations.

## Result (fill in from YOUR run; do not submit numbers you did not measure)

| Item | Value |
|---|---|
| Date and machine (CPU, RAM, Docker settings) | |
| Achieved requests/second (`http_reqs` rate) | |
| Dropped iterations | |
| p95 / p99 latency (`http_req_duration{name:pay}`) | |
| Failed requests | |
| Completed payments / total | |
| Thresholds passed? | |

If the target is not met, report the real number and the bottleneck you found; an honest result with analysis earns more than an invented pass.

## Resilience check (also required by the brief)

Run `docker compose stop aquaco`, then pay through ElectroCo while a payment to AquaCo times out: payments to ElectroCo must keep completing. Record what you saw here.
