# Rollback Procedure

Use this if a new version on `main` breaks the system.

1. Find the last good tag:
       git tag --list
2. Switch to it:
       git checkout phase-1
3. Rebuild and restart:
       docker compose down
       docker compose up -d --build
4. Check health (must return UP):
       curl http://localhost:8080/actuator/health
5. Open a GitHub Issue describing what broke, then fix it on a new branch.

Database note: Flyway migrations only move forward. Never edit an applied
migration. To undo a bad migration, add a new one (V3, V4...) that reverses it.