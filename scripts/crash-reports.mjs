#!/usr/bin/env node
// Prints the crash reports macOS wrote in the last hour: which process ended, when, and why. For a CI run whose simulator
// died: the reason is on the Mac's side, because nothing inside the simulator can be asked any more.
// Usage (macOS): node scripts/crash-reports.mjs [folder...]
import { readdirSync, readFileSync, statSync } from "node:fs";
import { homedir } from "node:os";
import { join } from "node:path";

const folders = process.argv.length > 2 ? process.argv.slice(2) : [join(homedir(), "Library/Logs/DiagnosticReports"), "/Library/Logs/DiagnosticReports"];
const anHourAgo = Date.now() - 60 * 60 * 1000;

function recentReports(folder) {
  try {
    return readdirSync(folder)
      .map((name) => join(folder, name))
      .filter((path) => statSync(path).isFile() && statSync(path).mtimeMs > anHourAgo);
  } catch {
    return []; // No such folder: no process has crashed yet.
  }
}

// An .ips file is one line of JSON (the header) and then a JSON document. Reports of another kind have no exception.
function summary(path) {
  try {
    const text = readFileSync(path, "utf8");
    const report = JSON.parse(text.slice(text.indexOf("\n") + 1));
    return JSON.stringify({ process: report.procName, time: report.captureTime, exception: report.exception, termination: report.termination });
  } catch {
    return "(not a crash report in JSON, or not readable)";
  }
}

const reports = folders.flatMap(recentReports);
for (const path of reports) console.log(`${path}\n  ${summary(path)}`);
console.log(`${reports.length} report(s) from the last hour.`);
