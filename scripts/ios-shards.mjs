#!/usr/bin/env node
// Splits the iOS simulator tests across macOS runners (KMP-3303). Reads module paths from stdin, one per line (the output
// of scripts/affected-modules.sh), and prints a GitHub Actions matrix: {"include":[{"shard":1,"tasks":"…"}, …]}.
// A selection lighter than SHARD_ABOVE stays on one runner, because a second runner costs about 7 minutes of set-up,
// simulator boot and shared compilation. A heavier one is split in two by weight, heaviest module first. There is always a
// shard 1, with no tasks when nothing is selected: it runs the Xcode build.
// Weights are rough link-and-run costs measured on CI (docs/BUILD_TIMES.md): the app links everything, a presentation
// module or the design system runs Compose UI tests, any other module runs plain tests.
// A list of shard numbers keeps only those: a retry of the ones that got no Mac (ADR 0041).
// Usage: scripts/affected-modules.sh iosSimulatorArm64Test <base> | node scripts/ios-shards.mjs [<shard>,<shard>]
import { readFileSync } from 'node:fs';

const TASK = 'iosSimulatorArm64Test';
const SHARD_ABOVE = 20;
const SHARDS = 2;

export function weight(module) {
  if (module === ':composeApp') return 6;
  if (module.endsWith(':presentation') || module === ':core:designsystem') return 3;
  return 1;
}

export function shards(modules) {
  const sorted = [...new Set(modules.map((m) => m.trim()).filter(Boolean))]
    .sort((a, b) => weight(b) - weight(a) || a.localeCompare(b));
  const total = sorted.reduce((sum, m) => sum + weight(m), 0);
  const count = total > SHARD_ABOVE ? SHARDS : 1;
  const load = Array(count).fill(0);
  const groups = Array.from({ length: count }, () => []);
  for (const module of sorted) {
    const lightest = load.indexOf(Math.min(...load));
    load[lightest] += weight(module);
    groups[lightest].push(module);
  }
  return { include: groups.map((group, i) => ({ shard: i + 1, tasks: group.map((m) => `${m}:${TASK}`).join(' ') })) };
}

if (import.meta.url === `file://${process.argv[1]}`) {
  const only = (process.argv[2] ?? '').split(',').filter(Boolean).map(Number);
  const { include } = shards(readFileSync(0, 'utf8').split('\n'));
  console.log(JSON.stringify({ include: include.filter(({ shard }) => only.length === 0 || only.includes(shard)) }));
}
