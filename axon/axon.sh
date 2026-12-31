#!/bin/sh
# Wakes AXON on macOS and Linux. The first start downloads what it needs.
cd "$(dirname "$0")" || exit 1
command -v node >/dev/null || { echo "AXON needs Node.js 22 or newer: https://nodejs.org"; exit 1; }
[ -d node_modules/koffi ] || npm install --omit=dev || exit 1
exec node axon.mjs
