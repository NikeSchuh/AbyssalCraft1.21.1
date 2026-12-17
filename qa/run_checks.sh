#!/usr/bin/env bash
# Run from any directory. Requires JDK 21, Python 3.11+, and NeoForge dependencies.
# GameTest uses the build's separate disposable game directory, never regular saves.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
wrapper=./gradlew
flags=(--no-daemon --console=plain)
if [[ "${ABYSSAL_OFFLINE:-0}" == 1 ]]; then
    flags+=(--offline)
fi
python3 qa/verify_port.py --require-license
"$wrapper" "${flags[@]}" build "$@"
shopt -s nullglob
binaries=()
for jar in build/libs/abyssalcraft-*.jar; do
    case "$jar" in
        *-sources.jar|*-javadoc.jar) ;;
        *) binaries+=("$jar") ;;
    esac
done
if (( ${#binaries[@]} != 1 )); then
    echo "Expected exactly one binary JAR; clean out stale builds and rerun." >&2
    exit 1
fi
python3 qa/verify_port.py --require-license --jar "${binaries[0]}"
mkdir -p build/qa
"$wrapper" "${flags[@]}" runGameTestServer "$@" 2>&1 | tee build/qa/gametest.log
# A build or server start is not a test pass. Require the runtime test summary.
if ! grep -Eq 'All ([4-9]|[1-9][0-9]+) required tests passed' build/qa/gametest.log; then
    echo "No GameTest summary with at least four required passes was seen; inspect build/qa/gametest.log." >&2
    exit 1
fi
