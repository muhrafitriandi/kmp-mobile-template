#!/usr/bin/env bash
# Regenerates the sha256 checksums in gradle/verification-metadata.xml (ADR 0020; kmp-build-logic skill,
# "Dependency verification"). Run it after any change to a dependency, a plugin or the Gradle wrapper.
#
# Usage: scripts/update-verification-metadata.sh [--add]
#   (default)  Clears every checksum, then records the ones this host resolves: versions no longer used drop out.
#   --add      Keeps the checksums and adds this host's. Run it on macOS after a Linux run (or the other way round):
#              some artifacts exist per host (the Kotlin/Native toolchain, aapt2). CI does both on Renovate PRs
#              (.github/workflows/verification-metadata.yml).
#
# Every resolvable configuration of every project is resolved (scripts/gradle/resolve-all-configurations.init.gradle.kts),
# iOS klibs included, so nothing waits for the task that happens to download it. Two tools are resolved outside any
# configuration, by the task that runs them: aapt2 (resource processing) and KSP's analysis API (Room). Those two tasks
# run again (--rerun) so they resolve even when their outputs are up to date.
#
# A warm Gradle cache skips parent POMs and BOMs it parsed before, so a local run can miss a few that a CI run with an
# empty cache downloads. The `verification-metadata` PR label runs this with no cache and is the reference.
set -euo pipefail
cd "$(dirname "$0")/.."

file=gradle/verification-metadata.xml
case "${1:-}" in
  --add) ;;
  "")
    # Keep the <configuration> block (the trusted sources and javadoc jars), drop the recorded components.
    if [ -f "$file" ]; then perl -0pi -e 's#<components>.*</components>#<components>\n   </components>#s' "$file"; fi
    ;;
  *) echo "Usage: $0 [--add]" >&2; exit 2 ;;
esac

${GRADLE:-./gradlew} --write-verification-metadata sha256 --no-configuration-cache \
  -I scripts/gradle/resolve-all-configurations.init.gradle.kts \
  resolveAllConfigurations :build-logic:convention:resolveAllConfigurations \
  :androidApp:processDebugResources --rerun :core:database:kspCommonMainKotlinMetadata --rerun
