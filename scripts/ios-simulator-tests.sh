#!/usr/bin/env bash
# Runs the given `<module>:iosSimulatorArm64Test` tasks on one simulator, in this order:
#   1. link every test binary, in a Gradle process that ends afterwards and gives its memory back;
#   2. boot the simulator and wait until its own first-launch work (widgets, health, indexing) is over;
#   3. run the tests. Gradle finds the binaries up to date, so the tests have the machine to themselves.
# The macOS runner has 3 CPUs and 7 GB. With the simulator booted before the link step, it fought the compiler the whole
# time, and the tests started at a load of 140 with 3 GB swapped out (KMP-5402). The first Compose UI test then overran
# runComposeUiTest's 60 s limit now and then (UncompletedCoroutinesError).
# The machine's state goes to build/reports/machine-state.log every 10 seconds, for a test that still stalls.
# Usage: scripts/ios-simulator-tests.sh <simulator name or UDID> <module>:iosSimulatorArm64Test...
set -uo pipefail

device="${1:?usage: scripts/ios-simulator-tests.sh <simulator> <test task>...}"
shift
tests=("$@")
links=()
for task in "${tests[@]}"; do links+=("${task%:iosSimulatorArm64Test}:linkDebugTestIosSimulatorArm64"); done

# Calm: one minute of load average at most twice the CPUs. After the limit the tests start anyway.
max_load=$(($(sysctl -n hw.ncpu) * 2))
settle_limit=300

load() { sysctl -n vm.loadavg | awk '{ print $2 }'; }

machine_state() {
  echo "$(date +%T) load $(load), swap $(sysctl -n vm.swapusage | awk '{ print $6 }'), busiest:$(
    ps -Aro %cpu,comm | sed -n 2,5p | sed 's|/.*/||' | tr -s ' \n' ' ')"
}

# A link failure fails the test call too, with its message, so this call's exit code is not needed.
./gradlew --no-daemon "${links[@]}" --continue

echo "Simulator: booting"
xcrun simctl bootstatus "$device" -b > /dev/null || exit 1
booted=$SECONDS
# EXPERIMENT (KMP-5402, removed before the merge): who floods the simulator's log, and does stopping apsd quiet it?
noisiest() {
  echo "EXPERIMENT $1, log lines of 20 s per process:"
  xcrun simctl spawn "$device" log show --last 20s --info --debug --style compact 2> /dev/null |
    awk '{ print $4 }' | sed 's/\[.*//' | sort | uniq -c | sort -rn | head -8
}
sleep 60; noisiest "before"
xcrun simctl spawn "$device" launchctl list | grep -i "apsd" || echo "EXPERIMENT no apsd in launchctl list"
xcrun simctl spawn "$device" launchctl bootout system/com.apple.apsd; echo "EXPERIMENT bootout exit $?"
xcrun simctl spawn "$device" launchctl list | grep -i "apsd" || echo "EXPERIMENT apsd is gone"
sleep 30; noisiest "after"
while awk "BEGIN { exit !($(load) > $max_load) }"; do
  if ((SECONDS - booted > settle_limit)); then
    echo "::warning::The simulator is still busy after $settle_limit s; the first UI test may be slow"
    break
  fi
  machine_state
  sleep 10
done
echo "Simulator: tests start $((SECONDS - booted)) s after the boot, $(machine_state)"

mkdir -p build/reports
while true; do machine_state; sleep 10; done > build/reports/machine-state.log &
watcher=$!
trap 'kill "$watcher" 2> /dev/null' EXIT

./gradlew "${tests[@]}" -Pios.simulator.device="$device" --continue
