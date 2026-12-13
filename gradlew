#!/usr/bin/env sh
# Bootstrap launcher for environments where Gradle is installed by CI or the user.
# This is intentionally not represented as the standard binary Gradle Wrapper.
set -eu
if ! command -v gradle >/dev/null 2>&1; then
  echo "Gradle is not installed. Use GitHub Actions (recommended) or install Gradle 8.9+." >&2
  exit 127
fi
exec gradle "$@"
