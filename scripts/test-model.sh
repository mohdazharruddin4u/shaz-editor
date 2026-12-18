#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
curl -fsSL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o "$TMP/json.jar"
javac -encoding UTF-8 -cp "$TMP/json.jar" -d "$TMP" app/src/main/java/com/cutcap/studio/Project.java app/src/main/java/com/cutcap/studio/TransitionPlan.java app/src/main/java/com/cutcap/studio/LookPresets.java tests/ProjectModelTest.java
java -cp "$TMP:$TMP/json.jar" com.cutcap.studio.ProjectModelTest
