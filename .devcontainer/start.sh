#!/usr/bin/env bash
# Runs at every start of the Codespace: Studio 64 in the background, on port 8064.
cd "$(dirname "$0")/../studio64" || exit 0
# the Codespace's forwarded address (Studio 64 only answers to the host names it knows)
if [ -n "${CODESPACE_NAME:-}" ]; then
  export STUDIO_ALLOWED_HOSTS="${CODESPACE_NAME}-8064.${GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN:-app.github.dev}"
fi
if ! curl -fs -o /dev/null http://127.0.0.1:8064/ 2>/dev/null; then
  setsid nohup node tools/start.mjs > /tmp/studio64.log 2>&1 < /dev/null &
fi
echo "Studio 64: see the Ports tab (port 8064). Log: /tmp/studio64.log"
