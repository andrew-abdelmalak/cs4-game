#!/usr/bin/env bash
# Copies the engine sources to build/teavm-src and swaps java.awt.Point for
# web.Point (teavm-src/web/Point.java), because TeaVM's class library supports
# only part of java.awt.Point. Nothing else in the engine changes.
set -euo pipefail
cd "$(dirname "$0")/.."
rm -rf build/teavm-src
mkdir -p build/teavm-src
cp -r src/engine src/exceptions src/model build/teavm-src/
mkdir -p build/teavm-src/web && cp teavm-src/web/Point.java build/teavm-src/web/
grep -rl 'java.awt.Point' build/teavm-src | xargs sed -i 's/import java\.awt\.Point;/import web.Point;/'
if grep -rn 'java\.awt' build/teavm-src/engine build/teavm-src/model build/teavm-src/exceptions; then echo "unswapped java.awt use remains" >&2; exit 1; fi
