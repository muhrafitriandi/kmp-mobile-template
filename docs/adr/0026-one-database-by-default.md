# 0026. One database by default, another only for a named reason

- Status: Proposed
- Date: 2026-12-20
- Decided by: the owner's review of Cycle 5 (items 2 and 3, Phase 43 in `docs/ROADMAP.md`); this ADR records it for acceptance

## Context and problem statement

The app keeps its tables in one Room database, `AppDatabase` in `core:database`, with each feature's entities and DAOs in a package of their own (`core.database.articles`, `core.database.backgroundtasks`). Two questions came up:

- Would a database per feature scale better than one long `entities = [...]` list?
- What should a project do when it does need a second database?

Facts that shape the answer:

- Room needs every entity listed in its `@Database` and every DAO exposed on the database class. Splitting the database doesn't remove that list; it spreads it over more files.
- Each database is its own file with its own connections, version, migrations, exported schemas and migration tests. Joins, foreign keys and transactions don't cross databases.
- One database is the common practice (Google's Now in Android keeps one in `core:database`, entities grouped by feature package, as here).
- Today the code can only open `AppDatabase`: the platform binding functions build it, and the tooling (`new-table.sh`, schema export, migration tests) assumes one database.

## Considered options

1. **One database per feature.** Each feature owns its tables end to end. Every feature pays for its own file, connections and migrations. A query across features, such as articles a background task touched, becomes two queries and a join in code, with no transaction around them. Dropped as overengineering.
2. **Only `AppDatabase`, ever.** Simple, but a project with a real reason for a second database has no supported way to open one.
3. **One `AppDatabase` by default, and a second database when one of the reasons below holds**, opened with the same factory call and generated with the same tools.

## Decision

Option 3.

- **`AppDatabase` is the default home of every table.** A feature's tables go in its own package in `core:database` (`core.database.<feature>`), added with `scripts/new-table.sh`.
- **Another database needs one of these reasons, named in its KDoc:**
  - **A different lifecycle:** data deleted as a whole on logout, or one database per account. Deleting a file is simpler and safer than deleting every row of a set of tables.
  - **A large cache that's safe to throw away:** rebuilt from the network, deleted under storage pressure or on a schema change, instead of migrated. Keeping it apart keeps the main database small and its migrations about data that matters.
  - **Different security needs:** data that must be encrypted at rest when the rest needn't be (an encrypted database brings its own driver and an ADR for that library).
- **Not a reason:** the size of the entity list, team ownership of a feature, or "a feature should own its storage". Feature packages inside `AppDatabase` already give each feature its own files.
- **The mechanics are the same for every database:** one generic factory opens any `@Database` class by file name, with the same driver and dispatchers. The tools work per database: schema export, migration tests and `new-table.sh`. A second database costs a `@Database` class, a binding and its tables, not new infrastructure.

## Consequences

- Good:
  - One database stays the easy path: one file, one version, joins and transactions across features.
  - A project with a real reason gets a second database without copying the platform code or the test setup.
  - The reasons are written down, so a review can ask "which one?" instead of debating it each time.
- Bad:
  - `AppDatabase`'s entity list grows with the app. It stays one list in one file, grouped by feature with the sample markers, and `new-table.sh` edits it.
  - A second database brings its own migrations and tests, and data in it can't be joined with `AppDatabase`'s. That cost is why it needs a reason.
- The scaffold check builds an app with two databases (a table and a migration in each), so the tooling for more than one keeps working.
