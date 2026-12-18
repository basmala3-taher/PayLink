# ADR-001: Modular Monolith as the Initial Architecture

- Status: Accepted
- Context: PayLink has tightly related financial workflows and a short delivery window.
- Decision: Keep one Spring Boot deployable with independently packaged business modules.
- Options:
  1. Modular monolith — simple local deployment, one transaction boundary, lower operational
     overhead; modules need strict dependency boundaries.
  2. Microservices — independent scaling and deployment; adds network failures, distributed
     transactions and operational overhead unsuitable for the current scope.
- Consequences: modules communicate through application interfaces and ports. A later service
  split is possible without changing domain rules if boundaries are respected.
