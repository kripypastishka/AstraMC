#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d); trap 'rm -rf "$out"' EXIT
find src -name '*.java' -print0 | xargs -0 javac --release 21 -d "$out"
java -cp "$out" dev.astramc.core.SelfTest
