# Local deployment and rollback

The GitHub Actions `deploy-local` job runs on the configured self-hosted runner after a successful push to `main`.

1. The job sets `PAYLINK_IMAGE_TAG` to the commit SHA.
2. `scripts/deploy-local.sh` builds the application image with that immutable tag and starts the Compose stack.
3. The script polls `/actuator/health` for up to five minutes.
4. After a healthy deployment, it records the last-known-good tag in `$HOME/.paylink-last-good-image` on the self-hosted runner.
5. If deployment or the health check fails, the script starts the previous tagged app image and checks health again. If no previous image exists, it reports that rollback cannot be performed automatically.

This is an application-image rollback on the existing local Compose stack. Database migrations are forward-only; a schema migration that is not backward compatible may require a separately prepared database recovery plan. Keep SQL backups before production-like migration tests.

Manual commands:

```bash
PAYLINK_IMAGE_TAG=<previous-good-commit-sha> docker compose up -d --no-build
curl --fail http://localhost:8080/actuator/health
```

The first deployment on a new runner has no previous known-good image. The team must run one successful deployment before the automatic rollback path can restore a previous version.
