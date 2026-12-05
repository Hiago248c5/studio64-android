#!/usr/bin/env bash
# Runs once, when the Codespace is created: the build tools, then Studio 64 itself.
set -euo pipefail
cd "$(dirname "$0")/.."
sudo apt-get update -qq
sudo apt-get install -y -qq --no-install-recommends build-essential python3 python3-venv python3-pip git ca-certificates xz-utils chromium fonts-liberation >/dev/null
REPO="${STUDIO64_REPO:-supermochi64/studio64}"
REF="${STUDIO64_REF:-main}"
if [ ! -d studio64/.git ]; then
  git clone --depth 1 --branch "$REF" "https://github.com/$REPO.git" studio64
fi
cd studio64
npm ci --no-audit --no-fund
echo "Studio 64 is installed. It starts on port 8064."
