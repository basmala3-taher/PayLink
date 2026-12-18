# Deployment comparison (price snapshot: 13 December 2026)

## Assumptions

- Linux/x86, on-demand, 730 hours/month, one small always-on application workload.
- USD, before tax, support, data transfer, backups, monitoring, load balancer, database storage and managed database charges.
- The figures below are compute-only planning estimates, not a production quote. A production PayLink deployment also needs SQL Server-compatible database capacity, RabbitMQ, persistent storage and backups; those are not included in the single-compute baseline.

| Option | Example monthly compute | Scaling | Risk / operational trade-off |
|---|---:|---|---|
| Local Docker Compose | $0 cloud compute; uses team laptop/electricity/internet | Manual; limited by one machine | Cheapest for demo and development, but laptop/network failure stops the stack; no managed HA or backup by default. |
| Cloud VM — AWS EC2 t3.small, EU Ireland | About **$16.64/month** compute (2 vCPU, 2 GiB; $0.0228/hour × 730). Storage, public IPv4, transfer and backups extra. | Vertical resize; horizontal scaling requires additional VMs and load balancing. | Full OS and Docker maintenance; one VM is a single failure domain. 2 GiB is a small demonstration baseline, not a recommended full production size for SQL Server + app + broker. |
| Managed containers — AWS ECS on Fargate, EU Ireland | About **$36.04/month** for one Linux/x86 task with 1 vCPU and 2 GiB (compute + memory, 730 hours). Additional tasks/services are billed separately. | Easier task replication and service-level scaling; pay for requested CPU/memory while tasks run. | Less host maintenance, but more cloud configuration and service/network/IAM knowledge; database and broker remain separate cost items. |

## Decision

Use Docker Compose locally for coursework and reproducible demonstrations. If the system were extended beyond the assignment, ECS/Fargate would reduce host administration and make scaling individual services easier; a VM would be the simpler lower-compute-cost first cloud step but requires the team to patch and operate the host. Neither estimate demonstrates that the 100-payments/second target is met; that needs a load test on the chosen deployment size.

## Pricing references

- AWS EC2 EU Ireland Linux t3.small: $0.0228/hour (regional comparison), checked for this report on 13 December 2026: https://compute.info/vm/aws/t3-small/ and https://aws.eu/ec2/pricing/on-demand/.
- AWS Fargate EU Ireland Linux/x86: $0.04048 per vCPU-hour and $0.004445 per GB-hour; 1 vCPU + 2 GiB × 730 hours ≈ $36.04: https://vmprices.com/serverless/fargate/ and https://aws.eu/fargate/pricing/.
- AWS notes that Fargate billing depends on requested vCPU, memory, OS, architecture and storage: https://aws.amazon.com/fargate/pricing/.

Prices vary by region and change. Re-check the provider calculator immediately before any real deployment.
