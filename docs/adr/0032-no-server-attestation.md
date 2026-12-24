# 0032. No Play Integrity or App Attest in the template

- Status: Proposed
- Date: 2026-12-23
- Decided by: Phase 52 in `docs/ROADMAP.md` (KMP-5204, owner-approved 2026-12-23)
- Builds on: [ADR 0031](0031-device-and-app-integrity.md) (the checks inside the app)

## Context and problem statement

The checks of ADR 0031 run inside the app, so whoever changes the app can remove them. Google Play Integrity and Apple App Attest answer the same question from outside: Google or Apple signs a statement about the app and the device, and **the app's own server** verifies it. Should the template include them?

## Considered options

1. **Include both clients now**, without a server part.
2. **Leave them out**, and say when and how to add them.

## Decision

Option 2. A statement the app checks itself proves nothing: the attacker changes the check. Without a server the code would only look like protection. Play Integrity also needs a Play Console project and has a daily quota, and App Attest doesn't run on the simulator.

Add them when all of this is true:
- the app has a backend that can refuse a request;
- there is something worth protecting there (payments, rewards, sign-up abuse);
- the backend sends a one-time value that the statement must contain, so an old statement can't be used again.

Then: an `AppAttestation` interface in `core:security` (`suspend fun token(challenge: String): Result<String, …>`), one implementation per platform, a `HeaderProvider` that sends the token with the requests that need it, and an ADR for the Play Integrity library. Let the server decide, and start by only logging: some honest devices fail.

## Consequences

- Good: no code that promises more than it does, and no Google Play dependency in every app.
- Bad: until an app adds this, a changed copy that hides from the checks in the app isn't noticed.