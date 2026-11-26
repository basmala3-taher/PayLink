# PayLink

Bill-payment and wallet backend (Spring Boot, SQL Server, Docker).

## Run
    docker compose up -d --build
    curl http://localhost:8080/actuator/health

Requires Docker Desktop. Optional: copy .env.example to .env to change the DB password.
