#!/usr/bin/env bash
# Compiles and runs the 44-check test suite against a throwaway data folder.
set -e
cd "$(dirname "$0")"
mkdir -p out
find src -name '*.java' > /tmp/lms-sources.txt
javac -d out @/tmp/lms-sources.txt
rm -rf data-test
java -cp out com.library.test.LibraryTests
