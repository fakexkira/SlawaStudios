#!/bin/sh
# Wakes ARGUS on macOS and Linux. The first start downloads what it needs.
cd "$(dirname "$0")" || exit 1
command -v node >/dev/null || { echo "ARGUS needs Node.js 22 or newer: https://nodejs.org"; exit 1; }
[ -d node_modules/electron ] || npm install || exit 1
exec npm start
