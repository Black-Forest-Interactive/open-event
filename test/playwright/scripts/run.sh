#!/bin/sh
# Entry point of the playwright container (podman-compose.yml and podman-compose.local.yml)
npm install --no-audit --no-fund --loglevel=error
npx playwright test
status=$?
npx tsx scripts/build-manifest.ts
exit $status
