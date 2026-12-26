// Temporary (KMP-6306): the real script against GitHub. Only "ios (1) got no Mac" and the PR are made up.
import { execFileSync } from 'node:child_process';
import { createIosRuns } from './ios-without-a-mac.mjs';
const sha = process.env.GITHUB_SHA;
const real = (path, method = 'GET', body) => {
  const out = execFileSync('gh', ['api', `repos/${process.env.GH_REPO}/${path}`, '-X', method, ...(body ? ['--input', '-'] : [])], { encoding: 'utf8', input: body && JSON.stringify(body) });
  if (method !== 'GET') console.log(`> ${method} ${path}`);
  return out ? JSON.parse(out) : null;
};
const sleep = (s) => execFileSync('sleep', [String(s)]);
const finished = (event) => { for (let i = 0; i < 40; i++) {
  const run = real(`actions/workflows/ios.yml/runs?head_sha=${sha}`).workflow_runs.find((r) => r.event === event && r.status === 'completed');
  if (run) return run; sleep(4); } throw new Error(`no ${event} run`); };
const show = () => real(`commits/${sha}/check-runs`).check_runs.forEach((c) => console.log(`  ${c.name}: ${c.status} ${c.conclusion} ${c.output.title ?? ''}`));
const first = finished('push');
const api = (path, method, body) => {
  if (path.startsWith('pulls?')) return [{ number: 0, labels: [{ name: 'ios' }], head: { sha, ref: 'KMP-6306-probe' } }];
  if (path.includes('event=schedule')) return { workflow_runs: [] };
  if (path.startsWith('check-runs/-1/')) return [{ title: '', message: 'The job was not acquired by Runner of type hosted' }];
  const answer = real(path, method, body);
  if (path === `actions/runs/${first.id}/jobs?per_page=100`) answer.jobs = answer.jobs.map((j) => (j.name === 'ios (1)' ? { ...j, id: -1, conclusion: 'cancelled', runner_id: 0 } : j));
  return answer;
};
const ios = createIosRuns(api);
show(); console.log('SETTLE the first run'); ios.settle(first.id); show();
console.log('RETRY'); ios.retry();
const second = finished('workflow_dispatch');
console.log(`retry run ${second.id}: actor=${second.actor.login} sha matches=${second.head_sha === sha}`);
console.log('SETTLE the retry'); ios.settle(second.id); show();
