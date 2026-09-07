#!/usr/bin/env bash
# Starts the browser interface at http://localhost:8080
set -e
cd "$(dirname "$0")"
if [ ! -d out ]; then
  echo "Compiling..."
  mkdir -p out
  find src -name "*.java" > /tmp/lms-sources.txt
  javac -d out @/tmp/lms-sources.txt
fi
java -cp out com.library.LibraryApplication --web "$@"
