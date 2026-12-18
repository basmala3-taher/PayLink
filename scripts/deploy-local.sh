#!/usr/bin/env bash
set -Eeuo pipefail
TAG="${PAYLINK_IMAGE_TAG:?PAYLINK_IMAGE_TAG must be set}"
STATE_FILE="${HOME}/.paylink-last-good-image"
PREVIOUS=""
[[ -f "$STATE_FILE" ]] && PREVIOUS="$(cat "$STATE_FILE")"
export PAYLINK_IMAGE_TAG="$TAG"
rollback() {
  status=$?
  if [[ $status -ne 0 ]]; then
    echo "Deployment failed; attempting rollback to ${PREVIOUS:-no previous image recorded}."
    if [[ -n "$PREVIOUS" ]]; then
      export PAYLINK_IMAGE_TAG="$PREVIOUS"
      docker compose up -d --no-build
      for attempt in $(seq 1 30); do
        if curl --fail --silent http://localhost:8080/actuator/health >/dev/null; then
          echo "Rollback to $PREVIOUS is healthy."; exit "$status"
        fi
        sleep 5
      done
      echo "Rollback health check failed."
    fi
  fi
  exit "$status"
}
trap rollback ERR
docker compose build
docker compose up -d --no-build
for attempt in $(seq 1 30); do
  if curl --fail --silent http://localhost:8080/actuator/health >/dev/null; then
    printf '%s' "$TAG" > "$STATE_FILE"
    trap - ERR
    echo "Deployment $TAG is healthy."
    exit 0
  fi
  sleep 10
done
echo "Application did not become healthy in time." >&2
false
