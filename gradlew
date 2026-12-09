#!/bin/sh
# Simple Gradle wrapper bootstrap (for CI / environments without full wrapper jar)
DIR="$(cd "$(dirname "$0")" && pwd)"
if [ -f "$DIR/gradle/wrapper/gradle-wrapper.jar" ]; then
  exec java -jar "$DIR/gradle/wrapper/gradle-wrapper.jar" "$@"
fi
# Fallback: use system gradle if available
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
echo "Please install Gradle or run 'gradle wrapper' first."
exit 1
