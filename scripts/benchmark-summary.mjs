#!/usr/bin/env node
// Macrobenchmark results as Markdown tables: every *-benchmarkData.json under the given directory (default: the
// :baselineprofile outputs). One value per run (start-up) shows as median, min and max, one per frame (scrolling) as
// percentiles. Usage: node scripts/benchmark-summary.mjs [dir]. scripts/benchmark.sh prints it, CI adds it to the summary.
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

const perRun = [];
const perFrame = [];
for (const file of files(root)) {
  const data = JSON.parse(readFileSync(file, 'utf8'));
  const device = data.context?.build?.model ?? '';
  for (const benchmark of data.benchmarks ?? []) {
    const test = `${benchmark.className.split('.').pop()}.${benchmark.name}`;
    for (const [metric, value] of Object.entries(benchmark.metrics ?? {})) {
      perRun.push([test, metric, value.median, value.minimum, value.maximum, device]);
    }
    for (const [metric, value] of Object.entries(benchmark.sampledMetrics ?? {})) {
      perFrame.push([test, metric, value.P50, value.P90, value.P95, value.P99, device]);
    }
  }
}

function printTable(columns, rows) {
  if (rows.length === 0) return;
  const line = (cells) => `| ${cells.join(' | ')} |`;
  const cell = (value) => (typeof value === 'number' ? value.toFixed(1) : value);
  console.log(['', line(columns), line(columns.map(() => '---')), ...rows.sort().map((row) => line(row.map(cell)))].join('\n'));
}

if (perRun.length + perFrame.length === 0) {
  console.log(`No Macrobenchmark results under ${root}.`);
} else {
  console.log('### Macrobenchmark');
  printTable(['Test', 'Metric', 'Median', 'Min', 'Max', 'Device'], perRun);
  printTable(['Test', 'Metric', 'P50', 'P90', 'P95', 'P99', 'Device'], perFrame);
}
