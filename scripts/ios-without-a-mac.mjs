#!/usr/bin/env node
// Takes an iOS run off its commit when GitHub had no Mac for it (ADR 0041), so the PR is as green as its other checks. It
// leaves a commit status that says which jobs didn't run. A run stays as it is when any job failed, or was cancelled for
// another reason: only a job that no runner ever took counts as "no Mac".
// Needs the gh CLI, GH_REPO=owner/repo and a GH_TOKEN that may read checks and write actions and statuses.
// Usage: node scripts/ios-without-a-mac.mjs <run id> [--dry-run]
import { execFileSync } from 'node:child_process';

const NO_RUNNER = 'was not acquired by Runner';
const PASSED = ['success', 'skipped', 'neutral'];

/** The names of the jobs that got no Mac, or none when the run says something about the code and has to stay. */
export function jobsWithoutAMac(jobs, messagesOf) {
  const unfinished = jobs.filter((job) => !PASSED.includes(job.conclusion));
  const gotNoMac = (job) => job.conclusion === 'cancelled' && !job.runner_id && messagesOf(job).some((message) => message.includes(NO_RUNNER));
  return unfinished.every(gotNoMac) ? unfinished.map((job) => job.name) : [];
}

function api(path, ...options) {
  const answer = execFileSync('gh', ['api', `repos/${process.env.GH_REPO}/${path}`, ...options], { encoding: 'utf8' });
  return answer ? JSON.parse(answer) : null;
}

function main([runId, option]) {
  const { jobs } = api(`actions/runs/${runId}/jobs?per_page=100`);
  const missing = jobsWithoutAMac(jobs, (job) => api(`check-runs/${job.id}/annotations`).map((annotation) => annotation.message));
  if (missing.length === 0) {
    console.log(`Run ${runId} stays as it is.`);
    return;
  }
  const description = `Skipped, GitHub had no Mac: ${missing.join(', ')}. The nightly run on main tests it.`;
  console.log(description);
  if (option === '--dry-run') return;
  // The status first: if the run can't be deleted, the red check stays.
  api(`statuses/${jobs[0].head_sha}`, '-X', 'POST', '-f', 'state=success', '-f', 'context=iOS without a Mac', '-f', `description=${description.slice(0, 140)}`);
  api(`actions/runs/${runId}`, '-X', 'DELETE');
}

if (import.meta.url === `file://${process.argv[1]}`) main(process.argv.slice(2));
