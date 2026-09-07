#!/usr/bin/env bash
# Builds the project if needed and starts it. No Maven, no database, no downloads.
set -e
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
  echo "Java (JDK 17 or newer) is required but 'javac' was not found on the PATH."
  exit 1
fi

if [ ! -d out ] || [ -n "$(find src -name '*.java' -newer out 2>/dev/null)" ]; then
  echo "Compiling..."
  mkdir -p out
  find src -name '*.java' > /tmp/lms-sources.txt
  javac -d out @/tmp/lms-sources.txt
  echo "Compiled."
fi

java -cp out com.library.LibraryApplication "$@"
