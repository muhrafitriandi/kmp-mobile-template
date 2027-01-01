# 0049. The server can ask for a newer version of the app

- Status: Proposed
- Date: 2027-01-02
- Builds on: [ADR 0031](0031-device-and-app-integrity.md) (a sheet that closes the app off)

## Context and problem statement

Old versions of an app stay on phones for years. Once the server stops supporting one, every request fails there, and the user only sees "Something went wrong".

## Considered options

1. **HTTP 426 (Upgrade Required) on any request.** The server already knows the version: every request carries it in `X-Device-Info`. No extra request and no new address.
2. **A request at each start that returns the lowest supported version.** One more request for every user, a version comparison in the app, and no answer while the app stays open.
3. **Google Play's in-app updates.** Android only, and it doesn't know what the server supports.

## Decision

- **The server answers 426** to a version it no longer supports, with or without the error envelope.
- **The HTTP client notices it in one place** (`VersionSupport`), so no feature handles it. `AppShell` then shows `UpdateSheet`: nothing closes it, and its button opens the store.
- **426 is `DataError.Network.UPDATE_REQUIRED`, never `DataError.Api`.** It counts as a failure that passes, so a write the user saved offline stays in the outbox and is sent after the update.
- **Nothing is remembered.** An updated app starts anew, and an app that is still too old hears it again on its first request.

## Consequences

- Good: no library, no extra request, no setting.
- Good: without a connection an old version still opens and shows what it stored.
- Bad: a server that answers 426 by mistake closes the app off until the user restarts it. The backend has to treat it with care.
- Your app: the iOS store address needs your Apple ID (`StorePage.ios.kt`).
