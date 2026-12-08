#!/usr/bin/env node
// Tests that failed and then passed on CI's retry (ADR 0008): one warning annotation each, so a flaky test shows on the PR
// instead of hiding behind a green check. Reads every JUnit XML under */build/test-results. Always exits 0.
// Usage: node scripts/flaky-tests.mjs [root]
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

const root = process.argv[2] ?? '.';

function* xmlFiles(dir, depth = 0) {
  let names;
  try { names = readdirSync(dir); } catch { return; }
  for (const name of names) {
    if (name === 'node_modules' || name === '.git' || name === '.gradle') continue;
    const path = join(dir, name);
    let stat;
    try { stat = statSync(path); } catch { continue; }
    if (stat.isDirectory()) {
      if (depth < 12) yield* xmlFiles(path, depth + 1);
    } else if (name.endsWith('.xml') && path.includes(join('build', 'test-results'))) {
      yield path;
    }
  }
}

const testCase = /<testcase\b[^>]*\bname="([^"]*)"[^>]*\bclassname="([^"]*)"[^>]*?(\/>|>([\s\S]*?)<\/testcase>)/g;
const flaky = new Set();
for (const file of xmlFiles(root)) {
  const runs = new Map();
  for (const match of readFileSync(file, 'utf8').matchAll(testCase)) {
    const key = `${match[2]}.${match[1]}`;
    const failed = /<failure\b|<error\b/.test(match[4] ?? '');
    runs.set(key, [...(runs.get(key) ?? []), failed]);
  }
  for (const [key, results] of runs) {
    if (results.length > 1 && results.some((failed) => failed) && !results[results.length - 1]) flaky.add(key);
  }
}

for (const key of [...flaky].sort()) {
  console.log(`::warning title=Flaky test::${key} failed, then passed on the retry. Fix it or quarantine it with an issue (kmp-unit-testing, "Flaky tests").`);
}
console.log(`${flaky.size} flaky test(s).`);
