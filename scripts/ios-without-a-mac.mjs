#!/usr/bin/env node
// Keeps a PR green when GitHub has no Mac for its iOS checks, and asks again until there is one (ADR 0041).
// GitHub can't be asked for a free Mac: a job that gets none is cancelled after about 15 minutes. Two commands:
//   settle <run id>  After an iOS run of a PR ended. When all it lacks is a Mac, the check "iOS tests" takes its place: it
//                    is neutral, never green, and names what passed and what waits. When a retry ran, the check gets its
//                    result. A run with a real failure stays as it is.
//   retry            On a schedule. Starts the jobs that got no Mac again: those of the last nightly run, and those of
//                    open PRs labelled `ios`. Only those jobs, on the same commit, at most MAX_TRIES times, and never
//                    while another iOS run waits or runs.
// Needs the gh CLI, GH_REPO=owner/repo and a GH_TOKEN that may read PRs and write actions and checks.
// Usage: node scripts/ios-without-a-mac.mjs settle <run id> | retry
import { execFileSync } from 'node:child_process';

const WORKFLOW = 'actions/workflows/ios.yml';
const LABEL = 'ios';
const CHECK = 'iOS tests';
/** One try every 3 hours: three days. GitHub itself allows 50 for a run. */
export const MAX_TRIES = 24;
const NO_RUNNER = 'was not acquired by Runner';
const PASSED = ['success', 'skipped', 'neutral'];

/** Sorts the jobs of a finished run. "No Mac" needs GitHub's own words: a job cancelled by hand got no runner either. */
export function sortJobs(jobs, messagesOf) {
  const gotNoMac = (job) => job.conclusion === 'cancelled' && !job.runner_id && messagesOf(job).some((message) => message.includes(NO_RUNNER));
  const unfinished = jobs.filter((job) => !PASSED.includes(job.conclusion));
  const missing = unfinished.filter(gotNoMac);
  return { missing, failed: unfinished.filter((job) => !missing.includes(job)), passed: jobs.filter((job) => job.conclusion === 'success') };
}

/** What the check says. `record` is kept in it, and is all that is known about a PR's missing jobs. */
export function checkOf(record) {
  const [conclusion, title] = {
    waiting: ['neutral', `Not tested yet: waiting for a Mac (${record.tries} of ${MAX_TRIES} tries)`],
    gaveUp: ['neutral', `Not tested: GitHub had no Mac in ${record.tries} tries`],
    fork: ['neutral', "Not tested: GitHub had no Mac, and a fork's PR isn't tried again"],
    passed: ['success', 'Passed, after waiting for a Mac'],
    failed: ['failure', 'Failed: see the iOS run'],
  }[record.state];
  const names = (jobs) => (jobs.length ? jobs.join(', ') : 'none');
  return {
    name: CHECK,
    status: 'completed',
    conclusion,
    output: {
      title,
      summary: `Tested commit: ${record.commit}\n\n- Passed: ${names(record.passed)}\n- Not tested: ${names(record.missing)}\n\nThe nightly run tests every module on \`main\` (ADR 0041).`,
      text: JSON.stringify(record),
    },
  };
}

/** The record after a run of the same head ended; null when the run says nothing new about it. */
export function nextRecord(record, { missing, failed, passed }, { commit, isFork }) {
  const names = (jobs) => jobs.map((job) => job.name).filter((name) => name.startsWith('ios ('));
  const sameCommit = record?.commit === commit;
  const allPassed = [...new Set([...(sameCommit ? record.passed : []), ...names(passed)])];
  if (failed.length > 0) return record && { ...record, state: 'failed', missing: names(missing), passed: allPassed };
  if (missing.length > 0) {
    if (!commit) return null;
    const tries = sameCommit ? record.tries : 1;
    const state = isFork ? 'fork' : tries >= MAX_TRIES ? 'gaveUp' : 'waiting';
    return { state, commit, tries, missing: names(missing), passed: allPassed };
  }
  // Passed only when every job that was missing ran. A run of another merge commit of this head ran them all anyway.
  if (!record || !commit || (sameCommit && !record.missing.every((name) => allPassed.includes(name)))) return null;
  return { ...record, state: 'passed', commit, missing: [], passed: allPassed };
}

export function createIosRuns(api, log = console.log) {
  const annotations = (job) => api(`check-runs/${job.id}/annotations`);
  const jobsOf = (run) => api(`actions/runs/${run.id}/jobs?per_page=100`).jobs;
  const sorted = (jobs) => sortJobs(jobs, (job) => annotations(job).map((annotation) => annotation.message));
  const runs = (query) => api(`${WORKFLOW}/runs?${query}`).workflow_runs;
  // A PR's own run or a retry of it, and not one somebody started by hand on the branch.
  const isPullRequestRun = (run) => ['success', 'failure'].includes(run.conclusion) &&
    (run.event === 'pull_request' || (run.event === 'workflow_dispatch' && run.actor.login === 'github-actions[bot]'));
  // Written by ios.yml: the PR's merge commit, which the run itself doesn't tell.
  const testedCommit = (jobs) => jobs.filter((job) => job.name === 'select ios tests').flatMap(annotations)
    .find((annotation) => annotation.title === 'Tested commit')?.message;

  function findCheck(sha) {
    const checks = api(`commits/${sha}/check-runs?check_name=${encodeURIComponent(CHECK)}`).check_runs;
    const check = checks.find((candidate) => candidate.app.slug === 'github-actions' && candidate.output.text);
    return check && { id: check.id, record: JSON.parse(check.output.text) };
  }

  function saveRecord(sha, record) {
    const check = findCheck(sha);
    if (check) api(`check-runs/${check.id}`, 'PATCH', checkOf(record));
    else api('check-runs', 'POST', { head_sha: sha, ...checkOf(record) });
    log(`${sha}: ${checkOf(record).output.title}`);
  }

  function settle(run) {
    const jobs = jobsOf(run);
    const result = sorted(jobs);
    const sha = run.head_sha;
    const isFork = run.head_repository?.full_name !== run.repository.full_name;
    const record = nextRecord(findCheck(sha)?.record, result, { commit: testedCommit(jobs), isFork });
    if (!record) return log(`Run ${run.id} stays as it is.`);
    saveRecord(sha, record);
    if (result.failed.length > 0 || result.missing.length === 0) return undefined;
    // The check first: if the run can't be deleted, its red result stays. GitHub picks the group a check belongs to, and
    // deletes the check with the run when it picked this one.
    api(`actions/runs/${run.id}`, 'DELETE');
    if (!findCheck(sha)) saveRecord(sha, record);
    return undefined;
  }

  /** Starts a kept run's missing jobs again. A re-run always tests the commit of the first try. */
  function rerunMissing(run) {
    const { missing, failed } = sorted(jobsOf(run));
    if (missing.length === 0) return log(`Run ${run.id}: no job without a Mac.`);
    if (run.run_attempt >= MAX_TRIES) return log(`Run ${run.id}: no Mac in ${run.run_attempt} tries, not tried again.`);
    log(`Run ${run.id}: ${missing.map((job) => job.name).join(', ')} again (try ${run.run_attempt + 1}).`);
    // GitHub starts every unfinished job again, or one. Next to a real failure it's one at a time, so that one isn't.
    if (failed.length === 0) api(`actions/runs/${run.id}/rerun-failed-jobs`, 'POST');
    else api(`actions/jobs/${missing[0].id}/rerun`, 'POST');
    return undefined;
  }

  function retryPullRequest({ number, head }) {
    const last = runs(`head_sha=${head.sha}&per_page=30`).find(isPullRequestRun);
    if (last?.conclusion === 'failure') {
      const { missing, failed } = sorted(jobsOf(last));
      if (failed.length > 0) return missing.length > 0 ? rerunMissing(last) : undefined;
      if (missing.length > 0) settle(last); // its own settle didn't happen
    }
    const record = findCheck(head.sha)?.record;
    if (record?.state !== 'waiting') return undefined;
    const tries = record.tries + 1;
    if (tries > MAX_TRIES) return saveRecord(head.sha, { ...record, state: 'gaveUp' });
    log(`PR ${number}: ${record.missing.join(', ')} again (try ${tries}).`);
    saveRecord(head.sha, { ...record, tries });
    const shards = record.missing.map((name) => name.match(/\d+/)[0]).join(',');
    return api(`${WORKFLOW}/dispatches`, 'POST', { ref: head.ref, inputs: { commit: record.commit, shards } });
  }

  function retry() {
    if (['queued', 'in_progress'].some((status) => runs(`status=${status}&per_page=1`).length > 0)) {
      return log('An iOS run waits or runs: nothing to start.');
    }
    const attempts = [];
    const [nightly] = runs('event=schedule&branch=main&per_page=1');
    if (nightly?.conclusion === 'failure') attempts.push(() => rerunMissing(nightly));
    api('pulls?state=open&per_page=100')
      .filter((pull) => pull.labels.some((label) => label.name === LABEL))
      .forEach((pull) => attempts.push(() => retryPullRequest(pull)));
    // One that can't be started, such as a branch with an old ios.yml, doesn't stop the others.
    for (const attempt of attempts) {
      try { attempt(); } catch (error) { log(`::warning title=iOS retry::${error.message.split('\n')[0]}`); }
    }
    return undefined;
  }

  return { settle: (id) => settle(api(`actions/runs/${id}`)), retry };
}

function gh(path, method = 'GET', body) {
  const input = body ? ['--input', '-'] : [];
  const answer = execFileSync('gh', ['api', `repos/${process.env.GH_REPO}/${path}`, '-X', method, ...input], { encoding: 'utf8', input: body && JSON.stringify(body) });
  return answer ? JSON.parse(answer) : null;
}

if (import.meta.url === `file://${process.argv[1]}`) {
  const [command, id] = process.argv.slice(2);
  const iosRuns = createIosRuns(gh);
  if (command === 'settle' && id) iosRuns.settle(id);
  else if (command === 'retry') iosRuns.retry();
  else {
    console.error('usage: node scripts/ios-without-a-mac.mjs settle <run id> | retry');
    process.exit(2);
  }
}
