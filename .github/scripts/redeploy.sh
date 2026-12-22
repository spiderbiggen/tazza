#!/usr/bin/env bash
# Asks Portainer to redeploy, when PORTAINER_WEBHOOK_URL is set.
set -euo pipefail

if [[ -z "${PORTAINER_WEBHOOK_URL:-}" ]]; then
  echo "::notice::PORTAINER_WEBHOOK_URL is not set, skipping the deployment"
  exit 0
fi
curl --fail --silent --show-error --retry 3 --max-time 60 -X POST "$PORTAINER_WEBHOOK_URL"
