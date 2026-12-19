#!/usr/bin/env bash
# Runs the given `<module>:iosSimulatorArm64Test` tasks on one booted simulator, in two Gradle calls: first every test
# binary is linked, then the tests run. In one call Gradle runs Kotlin/Native compile and link tasks (4 threads each)
# beside the tests on the 3-CPU macOS runner, and the first Compose UI test of a binary, which pays the cold start, then
# overran runComposeUiTest's 60 s timeout (UncompletedCoroutinesError; KMP-3602, run 50445646254). The second call
# finds the binaries up to date, so the tests have the machine to themselves.
# Usage: scripts/ios-simulator-tests.sh <simulator name or UDID> <module>:iosSimulatorArm64Test...
set -uo pipefail

device="${1:?usage: scripts/ios-simulator-tests.sh <simulator> <test task>...}"
shift
tests=("$@")
links=()
for task in "${tests[@]}"; do links+=("${task%:iosSimulatorArm64Test}:linkDebugTestIosSimulatorArm64"); done

# A link failure fails the second call too, with its message, so this call's exit code is not needed.
./gradlew "${links[@]}" --continue
./gradlew "${tests[@]}" -Pios.simulator.device="$device" --continue
