# 0041. iOS checks when GitHub has no Mac: a neutral check, then a retry

- Status: Proposed
- Date: 2026-12-26
- Decided by: KMP-6305 and KMP-6306 in `docs/ROADMAP.md`

## Context and problem statement

GitHub often has no free macOS runner. A job that waits for one is cancelled after about 15 minutes, and its run counts as failed. The PR shows a red check although nothing was tested, and a red check that means nothing teaches everyone to ignore red checks. The nightly run on `main` has the same problem: from 19 to 26 December 2026, three of eight had at least one job without a Mac, two of them every iOS test.

GitHub offers no way to ask for a free Mac first, nor an event for it. A workflow can't change the result of its own job either.

## Considered options

For a PR's red check:

1. **Remove the iOS checks from PRs.** Always green, but a PR that touches iOS code can't be tested before the merge.
2. **`continue-on-error` on the iOS jobs.** The cancelled job still shows, and a real test failure would turn green too.
3. **Leave the run and start it again until it gets a Mac.** The simplest, but the PR is red between two tries.
4. **Replace the run by a neutral check** that keeps what is still to be tested.

For running the checks later:

5. **Only with the next push, label or nightly run.** Nothing to build, but a check can stay skipped for good.
6. **Ask again on a schedule.** Asking is the only way to find out whether there is a Mac.

## Decision

Options 4 and 6, in `ios-without-a-mac.yml` and `scripts/ios-without-a-mac.mjs`.

1. **What counts as "no Mac":** the job was cancelled, no runner ever took it, and GitHub's own message on it says so. A failed test or build, a timeout and a job cancelled by hand never count.
2. **A PR that only lacks a Mac** gets the check `iOS tests`, and its run is deleted. The check is neutral, so the PR stays green, and it says "Not tested yet: waiting for a Mac", with the jobs that passed and the ones that wait. It turns green only when every one of them has passed, and red when a retry really fails.
3. **Every 3 hours** the missing jobs start again: those of the last nightly run on `main`, and those of every open PR with the `ios` label. Jobs that passed don't run again. Next to a real failure, only the job without a Mac starts again, and the run stays red.
4. **The commit stays the same.** A nightly job is re-run in its own run, which GitHub does on the original commit. A PR's retry gets the merge commit of the first try, and doesn't run when the branch has a newer commit: that one has its own checks.
5. **At most 24 tries,** which is three days. The check then says "Not tested: GitHub had no Mac in 24 tries". A new push or the label set again starts over. On `main`, the next nightly run takes over from the last one.
6. **Little to pay for.** A job that waits for a Mac uses no runner. A round is one short Linux job, and starts nothing while another iOS run waits or runs.
7. **Nightly runs keep their red result** until the missing jobs have run, so that it shows when `main` isn't tested.

This is no retry of a failed test: ADR 0008 (a failed device or simulator job is re-run by hand, at most once) stays as it is.

## Consequences

- Good: red on a PR means that something is wrong with its code, and neutral that something isn't tested yet.
- Good: the missing checks run without a push, a label or anyone watching.
- Bad: a PR can be merged before its iOS tests ran. A bug then shows in the nightly run on `main`.
- Bad: a check can wait up to 3 hours although a Mac is free, and longer when GitHub starts the schedule late, which it often does.
- Bad: the PR's first run still waits about 15 minutes until GitHub gives up. The iOS checks aren't required, so nobody has to wait for them.
- Bad: the log of a deleted run is gone. The check keeps which of its jobs passed.
- Bad: a retry uses the `ios.yml` of the PR's branch. A branch from before this change can't be tried again until `main` is merged into it.
- Bad: a PR from a fork stays green, but isn't tried again: a workflow can't be started on a fork's branch.
- Bad: "No Mac" is recognized by GitHub's message. If GitHub changes it, the red check is back; nothing turns green by mistake.
