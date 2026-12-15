#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
ref=$(cat "$root/upstream.lock")
if [[ $# -ne 0 || ! $ref =~ ^[0-9a-f]{40}$ ]]; then
  echo 'Expected a pinned Canvas SHA in upstream.lock' >&2; exit 2
fi
if ! java -version 2>&1 | grep -Eq 'version "25([."-])'; then
  echo 'JDK 25 required' >&2; exit 2
fi
work="$root/work/canvas-$ref"
mkdir -p "$root/work" "$root/dist"
if [[ -e "$work" ]]; then echo "Checkout already exists: $work. Use a clean workspace." >&2; exit 2; fi
git clone https://github.com/CraftCanvasMC/Canvas.git "$work"
git -C "$work" checkout --detach "$ref"
cd "$work"
grep -Eq '^mcVersion\s*=\s*26\.3\s*$' gradle.properties
./gradlew applyAllPatches
python3 "$root/tools/install-overlay.py" "$work"
./gradlew createPaperclipJar
mapfile -t jars < <(find canvas-server/build/libs -maxdepth 1 -type f -iname '*paperclip*.jar')
if [[ ${#jars[@]} -ne 1 ]]; then echo 'Expected exactly one paperclip JAR' >&2; exit 2; fi
cp "${jars[0]}" "$root/dist/astramc-26.3-0.1.0-dev.jar"
{ git rev-parse HEAD; git status --short; } > "$root/dist/upstream.txt"
(cd "$root/dist" && sha256sum astramc-26.3-0.1.0-dev.jar > SHA256SUMS)
