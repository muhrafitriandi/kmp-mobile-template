#!/usr/bin/env node
// Macrobenchmark results as a Markdown table: every *-benchmarkData.json under the given directory (default: the
// :baselineprofile outputs). Usage: node scripts/benchmark-summary.mjs [dir]. CI appends it to the job summary.
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

const root = process.argv[2] ?? 'baselineprofile/build/outputs';

function* files(dir) {
  let names;
  try { names = readdirSync(dir); } catch { return; }
  for (const name of names) {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) yield* files(path);
    else if (name.endsWith('-benchmarkData.json')) yield path;
  }
}

const rows = [];
for (const file of files(root)) {
  const data = JSON.parse(readFileSync(file, 'utf8'));
  for (const benchmark of data.benchmarks ?? []) {
    for (const [metric, value] of Object.entries(benchmark.metrics ?? {})) {
      rows.push([`${benchmark.className.split('.').pop()}.${benchmark.name}`, metric, value.median, value.minimum, value.maximum, data.context?.build?.model ?? '']);
    }
  }
}

if (rows.length === 0) {
  console.log(`No Macrobenchmark results under ${root}.`);
} else {
  console.log('### Macrobenchmark\n\n| Test | Metric | Median | Min | Max | Device |\n| --- | --- | --- | --- | --- | --- |');
  for (const [test, metric, median, min, max, device] of rows.sort()) {
    console.log(`| ${test} | ${metric} | ${median.toFixed(1)} | ${min.toFixed(1)} | ${max.toFixed(1)} | ${device} |`);
  }
}
