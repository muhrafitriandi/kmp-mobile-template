#!/usr/bin/env bash
# TEMPORARY (KMP-5402). For each of 3 fresh boots: the time of the first UI test, of a second run, and what the process did.
set -uo pipefail
kexe=$(find core/designsystem/build/bin -name test.kexe | head -1); echo "kexe $kexe"; sw_vers; sysctl -n hw.ncpu hw.memsize
udid=$(xcrun simctl list devices available -j | python3 -c "import json,sys; d=json.load(sys.stdin)['devices']; print(next(x['udid'] for k,v in sorted(d.items(), reverse=True) if 'iOS' in k for x in v if x['name'].startswith('iPhone')))")
filter='com.yandey.kmplate.core.designsystem.component.ButtonsUiTest.*'
mkdir -p probe
run() { # label
  local t0=$SECONDS; local start; start=$(date '+%Y-%m-%d %H:%M:%S')
  xcrun simctl spawn "$udid" "$PWD/$kexe" --ktest_filter="$filter" > "probe/$1.out" 2>&1 &
  local p=$! n=0
  while kill -0 $p 2>/dev/null; do
    sleep 4; n=$((n+1)); local pid; pid=$(pgrep -n -f 'test.kexe --ktest' || true)
    if [ $((n % 3)) = 1 ] && [ -n "$pid" ] && [ $n -lt 40 ]; then
      sample "$pid" 1 -mayDie -file "probe/$1-$n.sample" >/dev/null 2>&1 || true
      echo "   +$((SECONDS-t0)) s load $(sysctl -n vm.loadavg)"; ps -Aro %cpu,comm | sed -n 2,7p | sed 's|/.*/||'
    fi
  done
  wait $p; echo "=== $1: exit $? in $((SECONDS-t0)) s"; grep -E "\[ +(OK|FAILED) +\]|Error" "probe/$1.out" | head -9
  xcrun simctl spawn "$udid" log show --start "$start" --info --debug --style compact --predicate 'process == "test.kexe"' > "probe/$1.log" 2>&1 || true
}
for i in 1 2 3; do
  xcrun simctl shutdown "$udid" 2>/dev/null; xcrun simctl erase "$udid"; b=$SECONDS
  xcrun simctl boot "$udid"; xcrun simctl bootstatus "$udid" >/dev/null; echo "##### boot $i took $((SECONDS-b)) s"
  run "cold$i"; run "warm$i"
  echo "::group::cold$i process log ($(wc -l < probe/cold$i.log) lines), gaps over 1 s"
  python3 - "probe/cold$i.log" <<'P'
import sys,datetime,re
prev=None;pl=''
for l in open(sys.argv[1],errors='replace'):
    m=re.match(r'\d{4}-\d\d-\d\d (\d\d:\d\d:\d\d\.\d{3})',l)
    if not m: continue
    t=datetime.datetime.strptime(m[1],'%H:%M:%S.%f')
    if prev and (t-prev).total_seconds()>1: print(f'GAP {(t-prev).total_seconds():.1f}s\n  before: {pl[:300].rstrip()}\n  after:  {l[:300].rstrip()}')
    prev,pl=t,l
P
  echo "::endgroup::"
  for s in $(ls -t probe/cold$i-*.sample 2>/dev/null | tail -4); do echo "::group::$s"; sed -n '/Call graph/,/Thread_.*[^m]$/p' "$s" | cut -c1-210 | head -90; echo "::endgroup::"; done
done
