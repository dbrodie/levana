#!/usr/bin/env bash
# Regenerates Levana's static colour schemes (TASK-57.19). Prints the Kotlin for
# ui/theme/Theme.kt by default; pass "table" or "json" for the other outputs.
# Needs Node.js and network access for npm. The core colours are in colour-scheme/generate.mjs.
set -euo pipefail
here="$(cd "$(dirname "$0")/colour-scheme" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
cp "$here/package.json" "$work/"
(cd "$work" && npm install --silent --no-audit --no-fund >/dev/null)
# MCU's ES modules import without file extensions, so Node can't load them directly: bundle it
echo "export * from '@material/material-color-utilities';" > "$work/entry.mjs"
(cd "$work" && npx --no-install esbuild entry.mjs --bundle --format=esm --platform=node --log-level=warning --outfile=mcu.mjs)
node "$here/generate.mjs" "$work/mcu.mjs" "${1:-kotlin}"
