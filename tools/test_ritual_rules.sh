#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
staging="$(mktemp -d)"
trap 'rm -rf "$staging"' EXIT
compiler=javac
runtime=java
if [[ -n "${JAVA_HOME:-}" ]]; then compiler="$JAVA_HOME/bin/javac"; runtime="$JAVA_HOME/bin/java"; fi
"$compiler" --release 21 -d "$staging" src/main/java/com/shinoow/abyssalcraft/ritual/RitualRules.java tests/RitualRulesTest.java
"$runtime" -cp "$staging" com.shinoow.abyssalcraft.ritual.RitualRulesTest
