#!/usr/bin/env bash
# Prints the modules whose <test task> a change can break, one Gradle path per line (nothing: no module to test). The
# changed files are `git diff <base> HEAD`; the rules are :documentation:affectedModules (kmp-build-logic, "Affected
# modules"). The iOS and Android device workflows use it on PRs, against the first parent of the PR's merge commit.
# Usage: scripts/affected-modules.sh <iosSimulatorArm64Test|connectedAndroidDeviceTest> [<base>, default origin/main]
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
task="${1:?usage: scripts/affected-modules.sh <test task> [<base>]}"
base="${2:-origin/main}"

mkdir -p build
git diff --name-only "$base" HEAD > build/changed-files.txt
# shellcheck disable=SC2086 # GRADLE may carry arguments
${GRADLE:-./gradlew} --quiet :documentation:affectedModules \
  -Paffected.changedFiles=build/changed-files.txt -Paffected.testTask="$task" >&2
# The file has no final newline: read the last line too.
while IFS= read -r module || [ -n "$module" ]; do echo "$module"; done < "build/affected/$task.txt"
