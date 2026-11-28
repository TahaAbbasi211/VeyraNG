#!/usr/bin/env bash
# Builds a signed (or unsigned) minified release APK for Veyra on Linux/macOS/Git-Bash.
#
# Signing inputs come from environment variables or an optional keystore.properties at
# the project root — nothing is hard-coded:
#   VEYRA_KEYSTORE_FILE, VEYRA_KEYSTORE_PASSWORD, VEYRA_KEY_ALIAS, VEYRA_KEY_PASSWORD
#
# Usage:
#   export JAVA_HOME=/path/to/jdk21
#   export VEYRA_KEYSTORE_FILE=/path/to/veyra.jks
#   export VEYRA_KEYSTORE_PASSWORD=...
#   export VEYRA_KEY_ALIAS=veyra
#   ./scripts/build-release.sh
set -euo pipefail
cd "$(dirname "$0")/.."

echo "==> Veyra release build"

if [ -n "${VEYRA_KEYSTORE_FILE:-}" ]; then
  echo "Signing: enabled (keystore: $VEYRA_KEYSTORE_FILE)"
  [ -f "$VEYRA_KEYSTORE_FILE" ] || { echo "Keystore not found: $VEYRA_KEYSTORE_FILE" >&2; exit 1; }
  [ -n "${VEYRA_KEY_ALIAS:-}" ] || { echo "VEYRA_KEY_ALIAS is empty" >&2; exit 1; }
  [ -n "${VEYRA_KEYSTORE_PASSWORD:-}" ] || { echo "VEYRA_KEYSTORE_PASSWORD is not set" >&2; exit 1; }
elif [ -f keystore.properties ]; then
  echo "Signing: enabled via keystore.properties"
else
  echo "WARNING: no signing inputs found — the release APK will be UNSIGNED." >&2
fi

echo "==> assembleRelease (R8 minify + resource shrink)"
./gradlew assembleRelease

echo
echo "==> Output APKs:"
for apk in app/build/outputs/apk/release/*.apk; do
  echo "$(basename "$apk")"
  echo "  SHA-256: $(sha256sum "$apk" | cut -d' ' -f1)"
done

echo
echo "Done. See docs/RELEASE.md for the full release checklist."
