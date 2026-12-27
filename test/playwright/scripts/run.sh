#!/bin/sh
npm install --no-audit --no-fund --loglevel=error
npx playwright test
status=$?
npx tsx scripts/build-manifest.ts
exit $status
