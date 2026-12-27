# 0042. Removing a user's data

- Status: Proposed
- Date: 2026-12-27
- Decided by: KMP-6501 and KMP-6502 in `docs/ROADMAP.md`

## Context and problem statement

Signing out, or a user who asks for their data to be removed, has to leave nothing behind. The app keeps data in many places: preferences, the database, the Keychain or Keystore, pictures, copies of picked files, web pages' cookies, waiting background tasks. A list of them in a sign-out function is right on the day it is written, and the next storage is forgotten.

iOS adds one more: it keeps an app's Keychain items when the user deletes the app, so a new install could start signed in to the old account.

## Considered options

1. **Each feature clears its own data** on sign-out. A feature that forgets is noticed by nobody.
2. **Delete the app's folders** (Android has `ActivityManager.clearApplicationUserData`). It ends the app without a word, iOS has no equivalent, and open files (Room, DataStore) don't survive it.
3. **One call that asks every storage to empty itself,** with the storages found by dependency injection and a code rule that finds new ones.

## Decision

Option 3.

1. **`UserData.removeAll()`** (`core:common`) is the one call. It cancels the background tasks, empties every `UserDataStore`, and schedules the periodic tasks again. It runs in the app scope, so leaving the screen doesn't stop it. A store that fails doesn't stop the others; the call then returns a failure and can be made again.
2. **A `UserDataStore`** is a class next to its storage, bound with `@Single`. Koin collects them as a list. The module that knows how the data is kept also removes it, and features have nothing to do: their preferences and tables are emptied by `core:datastore` and `core:database`.
3. **`UserDataTest`** (`:architecture-test`) fails when a file uses a storage and nobody removes what it keeps, and for a database without a store.
4. **The app keeps running.** Open preferences go back to their defaults and tables become empty, so the screens on top follow.
5. **A test on the device looks at what is left.** `KoinGraphContractTest` fills the real app with a text, removes everything, and searches the bytes of every file for it. It also fails for a file nobody named, so a library that writes on its own is found too. For every new library, its ADR says whether it keeps data (`docs/adr/README.md`).
6. **Deleted rows leave the file.** SQLite keeps their text until the place is needed again. `removeEveryRow` ends with a checkpoint that cuts the log, after which neither file holds it.
7. **At the first launch after a reinstall on iOS,** `forgetEarlierInstall` removes the old Keychain items before anything else starts. The files folder being empty is the sign; after an update it never is.
8. **On iOS the HTTP client keeps no answers on the disk.** `NSURLSession` does so by default, in a file that nothing here read.

The key of the encrypted storage stays. It says nothing about the user, everything it encrypted is gone, and a key replaced while files are open would make them unreadable.

## Consequences

- Good: signing out is one line, and new storage can't be forgotten silently.
- Good: a feature's data is covered without code of its own.
- Bad: everything means everything: the theme and the language too. An app whose users expect to keep those stores them again after the call.
- Bad: what a screen already holds in memory stays until it is left. The caller navigates to a start screen after a sign-out.
- Not covered: what the server has, files the user saved outside the app, and the input of finished background tasks, which may stay in the bytes of WorkManager's own database until it is written over. Give a task an ID, not personal data.
- Not covered: a library that keeps data only after something the test doesn't do.