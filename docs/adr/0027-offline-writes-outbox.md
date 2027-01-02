# 0027. Saves that survive being offline: an outbox in `AppDatabase`, sent by a feature's background task

- Status: Proposed
- Date: 2026-12-20
- Decided by: Phase 45 in `docs/ROADMAP.md` (KMP-4503, owner-approved 2026-12-19), which revisits "Outbox / guaranteed delivery of offline writes" in "Decisions and not adopted"
- Builds on: [ADR 0017](0017-background-work.md) (background work), [ADR 0021](0021-core-background-dependencies.md) (`core:background`'s dependencies), [ADR 0026](0026-one-database-by-default.md) (one database)

## Context and problem statement

A save that fails because the device is offline is lost: the user sees an error and types it all again later. Phase 34 left an outbox out ("product-specific: conflict rules, ordering") and named `core:background`'s one-time tasks as its building block. Phase 45 asks for the outbox itself:
- a queue of pending writes as a table in `AppDatabase`;
- sent by `core:background` once the network is back, with retries;
- one request key per write, so a retry never saves twice;
- used by registration's save.

The question left open was where the outbox lives: in `core:background`, or in a new `core:sync`.

## Considered options

1. **In `core:background`.** It schedules the send, so it could own the queue too. But the queue is a Room table, so `core:background` would need `core:database`. That is a second exception to "a core depends on `core:common` only", and it would tie the scheduler to one storage. ADR 0021 asks for an ADR for every new exception, and none of the scheduler's code needs the table.
2. **A new `core:sync` module** that depends on `core:database` and `core:background`. That means two new exception edges and a module, `DependencyRulesTest` and Kover entries for about a hundred lines. A module of its own pays off when an app has a sync engine (pull, conflict rules, a sync status screen), which this template doesn't ship.
3. **Split along the existing lines, like `OfflineFirstPager`.**
   - The queue logic goes in `core:common` behind two small interfaces.
   - The table goes in `core:database`, which already depends on `core:common` and binds the store.
   - Each feature's send is a background task in its own `data/background`, which already uses `core:background`.
   
   No new module, no new dependency edge.

## Decision

Option 3.

1. **`core:common/sync`:**
   - `Outbox(kind, store)` is the queue of one feature (`kind`, for example `registration.profile`). `add(payload, requestKey)` queues a write.
   - `sendPending(sender)` sends the writes oldest first:
     - a sent write is removed;
     - a write the server refuses for good is removed and handed to `PendingWriteSender.onRejected`;
     - a failure a retry can fix stops the run with that error, keeping that write and the ones after it, in order.
   - `newRequestKey()` makes a random UUID per write.
   - `DataError.isTransient` moves here from `core:background` (no connection, a timeout, 429, a 5xx, an unknown network error), so the outbox and `toTaskOutcome()` agree on what a retry can fix.
2. **`core:database`:** the `pending_writes` table (`id`, `kind`, `payload`, a unique `request_key`, `attempts`) in `AppDatabase`, behind `PendingWriteDao`.
   - `RoomPendingWriteStore` binds it to `PendingWriteStore`, the one store of the app.
   - The table isn't a sample: `remove-samples.sh` leaves it in the shell's `AppDatabase`, next to the placeholder table.
3. **The feature** (live: registration):
   - **Save:** the repository sends at once with a new request key. If the failure is transient, it queues the write *with that same key*: if the first request did reach the server, the queued one is answered without a second save. It then keeps the item as pending and schedules its send task.
   - **The send task:** a one-time task with `TaskConstraints.Connected` and `ExistingTaskPolicy.Replace` (a running send may have read the queue before the new write; sending a write twice is safe because of its key).
   - **Retries:** with backoff, up to a dozen attempts, about half a day.
   - **What is kept:** the feature's own data (registration's `ProfileStatus`: `Sent`, `Pending`, `Rejected`) says what the user sees. The queue is never shown.
4. **The server's side:** the backend answers a repeated request key with its first answer and creates nothing again. Registration's stand-in backend does this, and fails with `NO_INTERNET` while the device is offline. A real app sends the key in an `Idempotency-Key` header (or whatever its API names).

## Consequences

- Good:
  - An offline save is kept, sent once, and survives the app being killed: the queue is in the database, and the task is persisted by WorkManager or the iOS queue.
  - No new module or dependency exception.
  - A feature adds the outbox with a `kind`, a sender and a task, and its unit tests use `FakePendingWriteStore` from `core:testing`.
- Bad:
  - **Conflicts and ordering across features stay the app's job.** One `kind` is sent in order, and different kinds are independent. A write the server refuses is dropped, and the feature shows it.
  - **A write that outlives every retry** stays queued until the feature's periodic task sends it (registration: about every hour, since [ADR 0050](0050-login-expired.md)). That task has a type of its own, because a periodic and a one-time task of one type replace each other.
  - **On iOS the send waits for a background window,** which the system picks. "When the network is back" means "the next window with a network", not at once.

## Validation

- **Unit tests:**
  - `OutboxTest`: order, the key kept across retries, a refusal dropped, one kind only, a failing store;
  - `ProfileRepositoryImplTest`: an offline save queued with the attempt's key and its task scheduled; sent once when back online; retried while still offline; a request whose answer was lost not saved twice; a refusal after the fact;
  - `CreateProfileViewModelTest`: the confirmation follows pending to sent.
- **Integration tests:** `RoomPendingWriteStoreIntegrationTest` (the table on a real database) and `AppDatabaseMigrationIntegrationTest.version5To6…`.
- **Manual, on both platforms:** a registration saved in airplane mode shows "Saved on this device", and once the network is back it is sent once and shows "Profile created".
