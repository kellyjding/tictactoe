#!/bin/bash
# Compiles the sketch's pure-Java classes plus tests/ and runs them. No libraries needed.
# Uses the JDK bundled with Processing unless JAVA_HOME is set.
set -e
cd "$(dirname "$0")"
JDK="${JAVA_HOME:-/Applications/Processing.app/Contents/app/resources/jdk}"
OUT=build/tests
rm -rf "$OUT"
mkdir -p "$OUT"
"$JDK/bin/javac" -Xlint:unchecked -d "$OUT" TangibleTicTacToe/*.java tests/*.java
"$JDK/bin/java" -cp "$OUT" TestRunner
