#!/usr/bin/env bash
# Runs the given `<module>:iosSimulatorArm64Test` tasks on one simulator, in this order:
#   1. link every test binary, in a Gradle process that ends afterwards and gives its memory back;
#   2. boot the simulator, stop its push service, and wait until its first-launch work (widgets, health, indexing) is over;
#   3. run the tests. Gradle finds the binaries up to date, so the tests have the machine to themselves.
# The macOS runner has 3 CPUs and 7 GB. With the simulator booted before the link step, it fought the compiler the whole
# time, and the tests started at a load of 140 with 3 GB swapped out (KMP-5402). The first Compose UI test then overran
# runComposeUiTest's 60 s limit now and then (UncompletedCoroutinesError).
# The machine's state goes to build/reports/machine-state.log every 10 seconds, for a test that still stalls.
# A simulator that died on the way (KMP-5404) is reported as such, with what macOS recorded about it: Gradle only says
# "device is not booted", once per module, which reads like failing tests. The run still fails.
# Usage: scripts/ios-simulator-tests.sh <simulator name or UDID> <module>:iosSimulatorArm64Test...
set -uo pipefail

device="${1:?usage: scripts/ios-simulator-tests.sh <simulator> <test task>...}"
shift
tests=("$@")
links=()
for task in "${tests[@]}"; do links+=("${task%:iosSimulatorArm64Test}:linkDebugTestIosSimulatorArm64"); done

# Calm: the CPUs are mostly idle, twice in a row. Not the load average, which still read 80 on an idle machine. After the
# limit the tests start anyway.
min_idle=70
settle_limit=300

# The second sample of top: the first one covers the time since the machine started.
idle_percent() { top -l 2 -n 0 -s 2 | awk '/^CPU usage/ { idle = int($7) } END { print idle + 0 }'; }

machine_state() {
  echo "$(date +%T) load $(sysctl -n vm.loadavg | awk '{ print $2 }'), swap $(sysctl -n vm.swapusage | awk '{ print $6 }'), busiest:$(
    ps -Aro %cpu,comm | sed -n 2,5p | sed 's|/.*/||' | tr -s ' \n' ' ')"
}

# A link failure fails the test call too, with its message, so this call's exit code is not needed.
./gradlew --no-daemon "${links[@]}" --continue

echo "Simulator: booting"
xcrun simctl bootstatus "$device" -b > /dev/null || exit 1
booted=$SECONDS
# On the runner, the simulator's push service logs without end: 100,000 lines in 20 s, which kept about half the
# CPUs busy. No test needs it, and it is back after the next boot.
xcrun simctl spawn "$device" launchctl bootout system/com.apple.apsd ||
  echo "::warning::Could not stop the simulator's push service (apsd); the tests may run on a busy machine"
calm=0
while ((calm < 2)); do
  if ((SECONDS - booted > settle_limit)); then
    echo "::warning::The machine is still busy $settle_limit s after the simulator's boot; the first UI test may be slow"
    break
  fi
  idle=$(idle_percent)
  if ((idle >= min_idle)); then calm=$((calm + 1)); else calm=0; fi
  echo "idle $idle %, $(machine_state)"
  sleep 5
done
echo "Simulator: iOS $(xcrun simctl getenv "$device" SIMULATOR_RUNTIME_VERSION), tests start $((SECONDS - booted)) s after the boot, $(machine_state)"

mkdir -p build/reports
while true; do machine_state; sleep 10; done > build/reports/machine-state.log &
watcher=$!
trap 'kill "$watcher" 2> /dev/null' EXIT

./gradlew "${tests[@]}" -Pios.simulator.device="$device" --continue
result=$?

is_booted() { xcrun simctl list devices booted | grep -q "$device"; }

if ((result != 0)) && ! is_booted; then
  echo "::error::The simulator died, so tests that had not finished by then have no result. The reason is in the log, under 'Crash reports' and 'CoreSimulator log'"
  echo "::group::Crash reports"
  node scripts/crash-reports.mjs
  echo "::endgroup::"
  echo "::group::CoreSimulator log"
  tail -n 80 "$HOME/Library/Logs/CoreSimulator/CoreSimulator.log"
  echo "::endgroup::"
fi
exit "$result"
