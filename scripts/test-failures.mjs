#!/usr/bin/env node
// Prints every failed test of the JUnit XML reports under **/build/test-results/ (and the device runs'
// **/build/outputs/androidTest-results/) as a GitHub Actions error annotation,
// with its message, so a failed CI run shows *why* without downloading the report artifact.
// Usage (CI, on failure): node scripts/test-failures.mjs [maxFailures=30]
import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";

const max = Number(process.argv[2] ?? 30);
const skip = new Set(["node_modules", ".git", ".gradle", "src"]);

function* reports(dir) {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    if (!entry.isDirectory() || skip.has(entry.name)) continue;
    const path = join(dir, entry.name);
    if (entry.name === "test-results" || entry.name === "androidTest-results") {
      for (const file of readdirSync(path, { recursive: true })) if (String(file).endsWith(".xml")) yield join(path, String(file));
    } else {
      yield* reports(path);
    }
  }
}

const decode = (text) => text.replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, '"').replace(/&apos;/g, "'").replace(/&#10;/g, "\n").replace(/&amp;/g, "&");
// GitHub annotations: one line, with %, CR and LF escaped.
const escape = (text) => text.replace(/%/g, "%25").replace(/\r/g, "%0D").replace(/\n/g, "%0A");

// The start of the stack trace, and every cause further down: Koin's own exception, for one, never says what went wrong.
const shortened = (text) => text.trim().split("\n").filter((line, index) => index < 40 || line.startsWith("Caused by:")).join("\n");

const failures = [];
for (const file of reports(".")) {
  const xml = readFileSync(file, "utf8");
  // Host runs put the text in message="…"; device runs (AGP) leave it out and write the stack trace as the body.
  for (const match of xml.matchAll(/<testcase name="([^"]*)" classname="([^"]*)"[^>]*>\s*<(failure|error)(?: message="([^"]*)")?[^>]*>([^<]*)/g)) {
    const text = match[4] ?? match[5];
    failures.push({ test: `${match[2]}.${match[1]}`, message: shortened(decode(text)) });
  }
}

for (const { test, message } of failures.slice(0, max)) console.log(`::error title=${escape(test)}::${escape(message)}`);
if (failures.length > max) console.log(`::warning title=More test failures::${failures.length - max} more failures, see the report artifact`);
console.log(`${failures.length} failed test(s) found in the JUnit reports.`);