# 0041. A PR stays green when GitHub has no Mac

- Status: Proposed
- Date: 2026-12-26
- Decided by: KMP-6305 in `docs/ROADMAP.md`

## Context and problem statement

GitHub often has no free macOS runner. A job that waits for one is cancelled after about 15 minutes, and its run counts as failed. The PR shows a red check although nothing was tested, and a red check that means nothing teaches everyone to ignore red checks. GitHub offers no way to ask for a free Mac first, and a workflow can't change the result of its own job.

## Considered options

1. **Remove the iOS checks from PRs.** Always green, but a PR that touches iOS code can't be tested before the merge.
2. **`continue-on-error` on the iOS jobs.** The cancelled job still shows, and a real test failure would turn green too.
3. **A Linux job that starts the iOS run elsewhere and waits for it.** It keeps a runner busy for up to 40 minutes, and has to test another commit than the PR's merge commit.
4. **A small workflow after the iOS run** that takes the run off the PR when a job got no Mac.

## Decision

Option 4: `ios-without-a-mac.yml` runs `scripts/ios-without-a-mac.mjs` after a PR's iOS run failed.

1. A job got no Mac when it was cancelled, no runner ever took it, and GitHub's message on it says so. Only when that is true for **every** job that didn't pass is the run deleted. One failed test or build keeps the run and its red check.
2. A green commit status, `iOS without a Mac`, names the jobs that didn't run, so a skipped test never looks like a passed one.
3. Nightly and manual runs keep their red result. The nightly run on `main` is what catches up, so it must be visible when it didn't happen.
4. Nothing is switched on or off: the next push, the `ios` label set again, or the nightly run asks for a Mac as usual.

## Consequences

- Good: red on a PR means that something is wrong with its code.
- Bad: a PR can be merged without its iOS tests. A bug then shows in the next nightly run on `main`.
- Bad: a deleted run can't be started again with "Re-run". Set the `ios` label again.
- Bad: the PR still waits about 15 minutes until GitHub gives up. The iOS checks aren't required, so nobody has to wait for them.
