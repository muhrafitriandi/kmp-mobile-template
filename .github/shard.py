# Experiment (KMP-3303): split module paths from stdin across N shards by a rough weight; print shard K's test tasks.
import sys

shards, me = int(sys.argv[1]), int(sys.argv[2]) - 1


def weight(m):
    if m == ":composeApp":
        return 6
    if m.endswith(":presentation") or m == ":core:designsystem":
        return 3
    return 1


mods = sorted((l.strip() for l in sys.stdin if l.strip()), key=lambda m: (-weight(m), m))
load, out = [0] * shards, [[] for _ in range(shards)]
for m in mods:
    i = load.index(min(load))
    load[i] += weight(m)
    out[i].append(m)
print(" ".join(m + ":iosSimulatorArm64Test" for m in out[me]))
