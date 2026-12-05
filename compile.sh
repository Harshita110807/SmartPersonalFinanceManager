#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_ROOT"

resolve_jdk21() {
  if [[ -n "${JAVA_HOME:-}" && -x "${JAVA_HOME}/bin/javac" ]]; then
    echo "$JAVA_HOME"
    return 0
  fi

  if /usr/libexec/java_home -v 21 >/dev/null 2>&1; then
    /usr/libexec/java_home -v 21
    return 0
  fi

  local brew_jdk="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
  if [[ -x "${brew_jdk}/bin/javac" ]]; then
    echo "$brew_jdk"
    return 0
  fi

  local brew_bin="/opt/homebrew/opt/openjdk@21"
  if [[ -x "${brew_bin}/bin/javac" ]]; then
    echo "$brew_bin"
    return 0
  fi

  return 1
}

JDK_HOME="$(resolve_jdk21 || true)"
if [[ -z "$JDK_HOME" ]]; then
  echo "Error: JDK 21 not found. Set JAVA_HOME or install openjdk@21 via Homebrew." >&2
  exit 1
fi

JAVAC="${JDK_HOME}/bin/javac"
echo "Using javac: $("$JAVAC" -version 2>&1)"

rm -rf out
mkdir -p out

SOURCES_FILE="$(mktemp)"
trap 'rm -f "$SOURCES_FILE"' EXIT
find src -name "*.java" | sort > "$SOURCES_FILE"

if [[ ! -s "$SOURCES_FILE" ]]; then
  echo "Error: No Java source files found under src/." >&2
  exit 1
fi

"$JAVAC" --release 21 -encoding UTF-8 -cp "lib/*" -d out @"$SOURCES_FILE"
echo "Compilation successful! Output written to out/"
