#!/bin/sh
# Compile StrokeTally's pure-Kotlin Core (Core.kt, Models.kt) together with tools/Harness.kt
# using the Kotlin 2.0.21 compiler jar from the Gradle cache, then run the JVM tests.
# Usage: sh golfscorecard-repo/tools/run_kotlin_harness.sh
set -e
REPO="$(cd "$(dirname "$0")/.." && pwd)"
WS="$(dirname "$REPO")"
JAVA_HOME="${JAVA_HOME:-$WS/.toolchain/jdk-17.0.21.1+2}"
JAVA="$JAVA_HOME/bin/java"
CACHE="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1"
COMPILER="$(find "$CACHE/org.jetbrains.kotlin/kotlin-compiler-embeddable" -name 'kotlin-compiler-embeddable-2.0.21.jar' | head -1)"
STDLIB="$(find "$CACHE/org.jetbrains.kotlin/kotlin-stdlib" -name 'kotlin-stdlib-2.0.21.jar' | head -1)"
REFLECT="$(find "$CACHE/org.jetbrains.kotlin/kotlin-reflect" -name 'kotlin-reflect-*.jar' | head -1)"
SCRIPT="$(find "$CACHE/org.jetbrains.kotlin/kotlin-script-runtime" -name 'kotlin-script-runtime-2.0.21.jar' | head -1)"
TROVE="$(find "$CACHE/org.jetbrains.intellij.deps/trove4j" -name 'trove4j-*.jar' | head -1)"
COROUTINES="$(find "$CACHE/org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm" -name 'kotlinx-coroutines-core-jvm-*.jar' | head -1)"
ANNOT="$(find "$CACHE/org.jetbrains/annotations" -name 'annotations-*.jar' | head -1)"
OUT="${TMPDIR:-/tmp}/golfscorecard-harness"
rm -rf "$OUT" && mkdir -p "$OUT"
SRC="$REPO/app/src/main/java/com/hosungna/golfscorecard"
"$JAVA" -cp "$COMPILER:$STDLIB:$REFLECT:$SCRIPT:$TROVE:$COROUTINES:$ANNOT" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
  -no-stdlib -classpath "$STDLIB" -jvm-target 17 -d "$OUT/core.jar" \
  "$SRC/Core.kt" "$SRC/Models.kt" "$REPO/tools/Harness.kt"
"$JAVA" -cp "$OUT/core.jar:$STDLIB" HarnessKt
