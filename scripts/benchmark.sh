#!/usr/bin/env bash
# Measures a release build of the app on the connected phone or emulator and prints the numbers.
# Usage: scripts/benchmark.sh <name>|all [Gradle arguments]
#   <name>  startup, scroll, or any other <Name>Benchmarks class in :baselineprofile, in lowercase
# Use a real phone with the screen on and unlocked, online, and not low on battery. An emulator is refused, because its
# numbers mislead; to only see that a benchmark runs, add
#   -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
# Guide: kmp-build-logic "Baseline profiles".
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
name="${1:-}"
args="android.testInstrumentationRunnerArguments"
filter=()

benchmarks() { find baselineprofile/src/main -name '*Benchmarks.kt'; }
if [ "$name" != all ]; then
  file="$(benchmarks | grep -i "/${name:-none}Benchmarks.kt$" || true)"
  if [ -z "$file" ]; then
    echo "Usage: scripts/benchmark.sh <name>|all, where <name> is one of:" >&2
    benchmarks | sed -E 's#.*/(.*)Benchmarks\.kt#  \1#' | tr '[:upper:]' '[:lower:]' | sort >&2
    exit 1
  fi
  filter=("-P$args.class=$(sed -n 's/^package //p' "$file").$(basename "$file" .kt)")
fi
shift

# Without the results of an earlier run, which the summary would show as this one's.
rm -rf baselineprofile/build/outputs/connected_android_test_additional_output/benchmarkRelease
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest --rerun \
  "-P$args.androidx.benchmark.enabledRules=Macrobenchmark" ${filter[@]+"${filter[@]}"} "$@"
node scripts/benchmark-summary.mjs
