#!/bin/bash
set -e
# Compiles and runs the tree-scan core on a plain JVM. No Android SDK or device needed.
P=$(cd "$(dirname "$0")/.." && pwd)
OUT=$(mktemp -d)
javac -encoding UTF-8 -d "$OUT" \
  "$P/src/com/sam/mukarrar/TreeSource.java" \
  "$P/src/com/sam/mukarrar/TreeFile.java" \
  "$P/src/com/sam/mukarrar/TreeGroup.java" \
  "$P/src/com/sam/mukarrar/TreeScanner.java" \
  "$P/src/com/sam/mukarrar/TreeDeleter.java" \
  "$P/src/com/sam/mukarrar/DocUris.java" \
  "$P/tests/TestTreeScan.java"
java -cp "$OUT" com.sam.mukarrar.TestTreeScan
