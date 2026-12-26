// Run: node --test scripts/*.test.mjs
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { MAX_TRIES, createIosRuns } from './ios-without-a-mac.mjs';

const REPO = 'owner/repo';
const HEAD = 'head';
const MERGE = 'merge-commit';
const NO_MAC = 'The job was not acquired by Runner of type hosted even after multiple attempts';

const job = (name, conclusion, message) => ({ name, conclusion, runner_id: message ? 0 : 7, message });
const select = job('select ios tests', 'success');
const passed = (shard) => job(`ios (${shard})`, 'success');
const failed = (shard) => job(`ios (${shard})`, 'failure');
const noMac = (shard) => job(`ios (${shard})`, 'cancelled', NO_MAC);
const run = (jobs, more = {}) => ({
  id: 1, event: 'pull_request', conclusion: jobs.every((j) => j.conclusion === 'success') ? 'success' : 'failure', head_sha: HEAD, run_attempt: 1,
  actor: { login: 'someone' }, repository: { full_name: REPO }, head_repository: { full_name: REPO }, jobs, ...more,
});
const retried = (jobs, more) => run(jobs, { id: 2, event: 'workflow_dispatch', actor: { login: 'github-actions[bot]' }, ...more });
const pullRequest = (more = {}) => ({ number: 5, labels: [{ name: 'ios' }], head: { sha: HEAD, ref: 'branch' }, ...more });

/** GitHub as far as the script uses it. `calls` lists what the script changed. */
function gitHub({ runs = [], pulls = [], active = [], checkGoesWithTheRun = false, record, refuses } = {}) {
  const calls = [];
  const jobs = [];
  const register = (item) => item.jobs.map((it) => (jobs.includes(it) ? it : (jobs.push(it), it))).map((it) => ({ ...it, id: jobs.indexOf(it) }));
  let check = record && { id: 9, app: { slug: 'github-actions' }, output: { text: JSON.stringify(record) } };
  const read = (path) => {
    const [url, query = ''] = path.split('?');
    if (/check-runs\/\d+\/annotations/.test(url)) {
      const it = jobs[url.split('/')[1]];
      if (it === select) return [{ title: 'Tested commit', message: MERGE }];
      return it.message ? [{ title: '', message: it.message }] : [];
    }
    if (url.endsWith('/check-runs')) return { check_runs: check ? [check] : [] };
    if (url.endsWith('/jobs')) return { jobs: register(runs.find((it) => it.id === Number(url.split('/')[2]))) };
    if (url.startsWith('actions/runs/')) return runs.find((it) => it.id === Number(url.split('/')[2]));
    if (url === 'pulls') return pulls;
    if (query.startsWith('status=')) return { workflow_runs: active.filter((status) => query.includes(`status=${status}&`)) };
    if (query.startsWith('event=schedule')) return { workflow_runs: runs.filter((it) => it.event === 'schedule').slice(0, 1) };
    return { workflow_runs: runs.filter((it) => query.includes(`head_sha=${it.head_sha}`)) };
  };
  const api = (path, method = 'GET', body) => {
    if (method === 'GET') return read(path);
    if (refuses?.(path, body)) throw new Error('HTTP 422: refused');
    if (path.startsWith('check-runs')) {
      check = { id: 9, app: { slug: 'github-actions' }, ...body };
      return check;
    }
    calls.push([method, path, body].filter(Boolean));
    if (method === 'DELETE' && checkGoesWithTheRun) check = undefined;
    return null;
  };
  const logs = [];
  return { ...createIosRuns(api, (line) => logs.push(line)), calls, logs, check: () => check, record: () => check && JSON.parse(check.output.text) };
}
const waiting = (more = {}) => ({ state: 'waiting', commit: MERGE, tries: 1, missing: ['ios (1)'], passed: ['ios (2)'], ...more });
const dispatched = (commit, shards) => ['POST', 'actions/workflows/ios.yml/dispatches', { ref: 'branch', inputs: { commit, shards } }];

test('a run that only lacks a Mac is replaced by a neutral check that keeps what passed', () => {
  const github = gitHub({ runs: [run([select, noMac(1), passed(2)])] });
  github.settle(1);
  assert.equal(github.check().conclusion, 'neutral');
  assert.deepEqual(github.record(), waiting());
  assert.deepEqual(github.calls, [['DELETE', 'actions/runs/1']]);
});

test('the check is written again when GitHub deleted it with the run', () => {
  const github = gitHub({ runs: [run([select, noMac(1), passed(2)])], checkGoesWithTheRun: true });
  github.settle(1);
  assert.deepEqual(github.record(), waiting());
});

for (const [name, jobs] of Object.entries({
  'a failed test': [select, noMac(1), failed(2)],
  'a job cancelled by hand': [select, job('ios (1)', 'cancelled', 'The run was canceled by someone')],
  'a job cancelled while it ran': [select, job('ios (1)', 'cancelled')],
  'a job that timed out': [select, job('ios (1)', 'timed_out')],
  'a run that passed': [select, passed(1)],
})) {
  test(`${name}: the run stays as it is`, () => {
    const github = gitHub({ runs: [run(jobs)] });
    github.settle(1);
    assert.deepEqual([github.calls, github.check()], [[], undefined]);
  });
}

test("a fork's PR stays green and isn't tried again", () => {
  const github = gitHub({ runs: [run([select, noMac(1)], { head_repository: { full_name: 'fork/repo' } })], pulls: [pullRequest()] });
  github.settle(1);
  assert.equal(github.record().state, 'fork');
});

test('a retry that passed turns the check green', () => {
  const github = gitHub({ runs: [retried([select, passed(1)])], record: waiting({ tries: 3 }) });
  github.settle(2);
  assert.equal(github.check().conclusion, 'success');
  assert.deepEqual(github.record().passed, ['ios (2)', 'ios (1)']);
});

test('a retry in which not every missing job ran does not turn the check green', () => {
  const github = gitHub({ runs: [retried([select])], record: waiting() });
  github.settle(2);
  assert.equal(github.record().state, 'waiting');
});

test('a retry with a failed test turns the check red and stays', () => {
  const github = gitHub({ runs: [retried([select, failed(1)])], record: waiting() });
  github.settle(2);
  assert.equal(github.check().conclusion, 'failure');
  assert.deepEqual(github.calls, []);
});

test('a retry without a Mac waits on, and gives up after the last try', () => {
  for (const [tries, state] of [[3, 'waiting'], [MAX_TRIES, 'gaveUp']]) {
    const github = gitHub({ runs: [retried([select, noMac(1)])], record: waiting({ tries }) });
    github.settle(2);
    assert.deepEqual(github.record(), waiting({ tries, state }));
    assert.equal(github.check().conclusion, 'neutral');
    assert.deepEqual(github.calls, [['DELETE', 'actions/runs/2']]);
  }
});

test('retry starts only the missing jobs of a PR, on the same commit', () => {
  const github = gitHub({ pulls: [pullRequest()], record: waiting({ missing: ['ios (1)', 'ios (2)'], passed: [] }) });
  github.retry();
  assert.deepEqual(github.calls, [dispatched(MERGE, '1,2')]);
  assert.equal(github.record().tries, 2);
});

test('retry leaves a PR alone when it lost the label, passed, or used its tries', () => {
  for (const [labels, record] of [[[], waiting()], [[{ name: 'ios' }], waiting({ state: 'passed' })], [[{ name: 'ios' }], waiting({ tries: MAX_TRIES })]]) {
    const github = gitHub({ pulls: [pullRequest({ labels })], record });
    github.retry();
    assert.deepEqual(github.calls, []);
  }
});

test('retry settles a run whose own settle did not happen, then starts its missing job', () => {
  const github = gitHub({ runs: [run([select, noMac(1), passed(2)])], pulls: [pullRequest()] });
  github.retry();
  assert.deepEqual(github.calls, [['DELETE', 'actions/runs/1'], dispatched(MERGE, '1')]);
});

test('retry starts nothing while an iOS run waits or runs', () => {
  for (const status of ['queued', 'in_progress']) {
    const github = gitHub({ pulls: [pullRequest()], record: waiting(), active: [status] });
    github.retry();
    assert.deepEqual(github.calls, []);
  }
});

test('retry starts the missing jobs of the last nightly run', () => {
  const nightly = (jobs, more) => gitHub({ runs: [run(jobs, { event: 'schedule', ...more })] });
  const calls = (github) => (github.retry(), github.calls);
  assert.deepEqual(calls(nightly([select, noMac(1), passed(2)])), [['POST', 'actions/runs/1/rerun-failed-jobs']]);
  assert.deepEqual(calls(nightly([select, failed(1), passed(2)])), []);
  assert.deepEqual(calls(nightly([select, noMac(1)], { run_attempt: MAX_TRIES })), []);
  // Next to a real failure only the job without a Mac starts again: job 2 is `ios (1)`.
  assert.deepEqual(calls(nightly([select, failed(2), noMac(1)])), [['POST', 'actions/jobs/2/rerun']]);
});

test('a PR that can not be started does not stop the others', () => {
  const other = pullRequest({ head: { sha: HEAD, ref: 'old' } });
  const github = gitHub({ pulls: [other, pullRequest()], record: waiting(), refuses: (path, body) => body?.ref === 'old' });
  github.retry();
  assert.deepEqual(github.calls, [dispatched(MERGE, '1')]);
});
