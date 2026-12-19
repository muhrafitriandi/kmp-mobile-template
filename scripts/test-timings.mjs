#!/usr/bin/env node
// Prints when each test class ran and how long it took, from the JUnit XML reports under **/build/test-results/, and
// the slowest tests. Classes are in start order, so tests that ran at the same time (Gradle runs test tasks in
// parallel) show up as overlapping intervals. It goes to the log and, in GitHub Actions, to the job summary, so a slow
// or timed-out test can be told apart from a stuck one without downloading the report artifact.
// Usage (CI, always): node scripts/test-timings.mjs [slowest=15]
import { appendFileSync, readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";

const slowest = Number(process.argv[2] ?? 15);
const skip = new Set(["node_modules", ".git", ".gradle", "src"]);

function* reports(dir) {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    if (!entry.isDirectory() || skip.has(entry.name)) continue;
    const path = join(dir, entry.name);
    if (entry.name === "test-results") {
      for (const file of readdirSync(path, { recursive: true })) if (String(file).endsWith(".xml")) yield join(path, String(file));
    } else {
      yield* reports(path);
    }
  }
}

const attribute = (tag, name) => tag.match(new RegExp(`\\b${name}="([^"]*)"`))?.[1];
const seconds = (value) => Number(value ?? 0);
const shortName = (name) => name.split(".").pop();

const suites = [];
const tests = [];
for (const file of reports(".")) {
  const xml = readFileSync(file, "utf8");
  const suite = xml.match(/<testsuite\b[^>]*>/)?.[0];
  if (!suite) continue;
  const name = attribute(suite, "name");
  const start = Date.parse(attribute(suite, "timestamp") ?? "");
  const time = seconds(attribute(suite, "time"));
  const failed = seconds(attribute(suite, "failures")) + seconds(attribute(suite, "errors"));
  suites.push({ name, start, time, count: seconds(attribute(suite, "tests")), failed });
  for (const match of xml.matchAll(/<testcase\b[^>]*>/g)) {
    tests.push({ name: `${shortName(attribute(match[0], "classname") ?? name)}.${attribute(match[0], "name")}`, time: seconds(attribute(match[0], "time")) });
  }
}

if (suites.length === 0) {
  console.log("No JUnit reports found.");
  process.exit(0);
}

const first = Math.min(...suites.map((suite) => suite.start).filter(Number.isFinite));
const clock = (start) => (Number.isFinite(start) ? `+${((start - first) / 1000).toFixed(0)} s` : "?");
const lines = [
  "### Test classes, in start order",
  "",
  "| Start | Duration | Class | Tests | Failed |",
  "| --- | --- | --- | --- | --- |",
  ...suites
    .sort((a, b) => a.start - b.start)
    .map((suite) => `| ${clock(suite.start)} | ${suite.time.toFixed(1)} s | ${shortName(suite.name)} | ${suite.count} | ${suite.failed || ""} |`),
  "",
  `### The ${slowest} slowest tests`,
  "",
  "| Duration | Test |",
  "| --- | --- |",
  ...tests
    .sort((a, b) => b.time - a.time)
    .slice(0, slowest)
    .map((test) => `| ${test.time.toFixed(1)} s | ${test.name} |`),
  "",
];

console.log(lines.join("\n"));
if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY, `${lines.join("\n")}\n`);
