#!/usr/bin/env bash
# Usage: run-annotated.sh "<title>" <command...>
# Runs the command. If it fails, its last 40 lines are posted as an error
# annotation, so the reason shows in the run summary (full logs need sign-in).
set -o pipefail
title="$1"
shift
log="$(mktemp)"
if "$@" 2>&1 | tee "$log"; then
  exit 0
fi
message="$(tail -n 40 "$log" | sed -e 's/%/%25/g' -e 's/\r//g' | sed -e ':a' -e 'N' -e '$!ba' -e 's/\n/%0A/g')"
echo "::error title=${title}::${message}"
exit 1
