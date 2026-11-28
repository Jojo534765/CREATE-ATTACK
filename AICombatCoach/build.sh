#!/usr/bin/env bash
set -euo pipefail
PROJECT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
GRADLE_VERSION="9.8.2"
if ! command -v java >/dev/null 2>&1; then echo "Java 25+ is required." >&2; exit 1; fi
JAVA_MAJOR="$(java -XshowSettings:properties -version 2>&1 | awk '/java.specification.version =/ {print $3; exit}')"
if [[ -z "${JAVA_MAJOR}" || "${JAVA_MAJOR}" -lt 25 ]]; then echo "Java 25+ required; found ${JAVA_MAJOR:-unknown}." >&2; exit 1; fi
GRADLE_BIN=""
if command -v gradle >/dev/null 2>&1 && [[ "$(gradle --version | awk '$1=="Gradle"{print $2;exit}')" == "$GRADLE_VERSION" ]]; then GRADLE_BIN="$(command -v gradle)"; fi
if [[ -z "$GRADLE_BIN" ]]; then
 CACHE_DIR="${XDG_CACHE_HOME:-$HOME/.cache}/ai-combat-coach"; GRADLE_HOME="$CACHE_DIR/gradle-$GRADLE_VERSION"; GRADLE_BIN="$GRADLE_HOME/bin/gradle"
 if [[ ! -x "$GRADLE_BIN" ]]; then mkdir -p "$CACHE_DIR"; TMP_ZIP="$(mktemp "$CACHE_DIR/gradle.XXXXXX.zip")"; trap 'rm -f "$TMP_ZIP"' EXIT
 curl --fail --location --retry 3 "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" --output "$TMP_ZIP"
 unzip -q "$TMP_ZIP" -d "$CACHE_DIR"; rm -f "$TMP_ZIP"; trap - EXIT; fi
fi
"$GRADLE_BIN" -p "$PROJECT_DIR" clean build --no-daemon
echo "Build successful. JAR(s):"; find "$PROJECT_DIR/build/libs" -maxdepth 1 -type f -name '*.jar' -printf '%f\n'
