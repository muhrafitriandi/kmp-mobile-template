# 0044. Temporary stores

- Status: Proposed
- Date: 2026-12-27
- Decided by: KMP-6702 in `docs/ROADMAP.md`

## Context and problem statement

A flow over several screens (a checkout, a long form) keeps a draft on the device, so that it survives when the system ends the app. A user who leaves in the middle leaves the draft behind, and nothing ever removes it. A stale address then turns up in the next order, or stays on the device for years.

## Considered options

1. **A lifetime for each store,** with a scope: until the app ends, until the user signs out, until the flow is left. Data that ends with the app belongs in memory or in the screen's saved state, signing out removes everything already ([0042](0042-remove-user-data.md)), and leaving a flow can't be recognized reliably: the app may simply never come back.
2. **Two kinds of store, persistent and temporary.** A temporary one has limits in time.
3. **A background job that deletes old files.** iOS rarely runs one for an app that is hardly used, which is the case that matters.

## Decision

Option 2.

1. **`createPersistent` or `createTemporary`.** The name says how long the data stays, so nobody chooses without noticing. `create` is gone.
2. **Two required limits:** `expiresAfter` the last change, and `atMost` since the value was first saved. Whichever comes first ends it. Without the second, a draft that is touched every day would stay forever. There is no default and no global setting: a payment and a survey differ.
3. **Reading extends nothing,** and neither does an update that changes nothing.
4. **Once it is over, nobody gets the value.** The store is the only way to it and looks at the time on every read and every change. Who observes it gets the default at that moment. If the phone's clock was set back, the value is over too.
5. **The file is deleted** when it is next read or changed, or at the start of the app, in the background after the first frame. The times are the first line of the file, in plain text also when the value is encrypted, so the cleanup needs neither the key nor a store that still exists.
6. **`clear()`** ends it at once: call it when the flow is completed or discarded.
7. **No backup** takes these files along.

Tables have no lifetime of their own: every query would need the filter.

## Consequences

- Good: a flow that nobody finishes cleans up after itself, also when `clear()` was forgotten.
- Good: no screen, ViewModel or repository compares times.
- Bad: the file of an app that is never opened again stays until the app is deleted. Its content is never used, and `encrypted = true` keeps it from being read.
- Bad: what a screen already shows stays on it. Read the store again before the last step, such as sending the order.
- Bad: changing a store from persistent to temporary starts it empty, and its old file stays until the user's data is removed.
