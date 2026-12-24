#!/usr/bin/env bash
# TEMPORARY (KMP-5402). today: boot, link, test (as ios.yml does). after: link, stop the daemons, boot, wait, test.
set -uo pipefail
udid=$(xcrun simctl list devices available -j | python3 -c "import json,sys; d=json.load(sys.stdin)['devices']; print(next(x['udid'] for k,v in sorted(d.items(), reverse=True) if 'iOS' in k for x in v if x['name'].startswith('iPhone')))")
modules=(:core:designsystem :core:presentation :feature:articles:presentation)
state() { # one line: time, load, swap, free memory, the busiest processes
  echo "PROBE $1 +$((SECONDS-t0))s load$(sysctl -n vm.loadavg | tr -d '{}') swap $(sysctl -n vm.swapusage | awk '{print $6}') free $(memory_pressure -Q | awk '/free/{print $NF}') | $(ps -Aro %cpu,comm | sed -n 2,6p | sed 's|/.*/||' | tr -s ' ' | tr '\n' ',')"
}
watch() { while true; do state "$1"; sleep "$2"; done; }
boot() { t0=$SECONDS; xcrun simctl boot "$udid"; xcrun simctl bootstatus "$udid" >/dev/null; echo "PROBE booted in $((SECONDS-t0)) s"; }
link() { t0=$SECONDS; ./gradlew "${modules[@]/%/:linkDebugTestIosSimulatorArm64}" -q; echo "PROBE linked in $((SECONDS-t0)) s"; }
case $1 in
  today*) boot; watch link 60 & w=$!; link; kill $w;;
  after*) link; ./gradlew --stop; boot; t0=$SECONDS
    for _ in $(seq 30); do state settle; [ "$(sysctl -n vm.loadavg | awk '{print ($2 < 6)}')" = 1 ] && break; sleep 10; done;;
esac
t0=$SECONDS; watch test 5 & w=$!
./gradlew "${modules[@]/%/:iosSimulatorArm64Test}" -Pios.simulator.device="$udid" --continue; code=$?
kill $w; node scripts/test-timings.mjs; exit $code
