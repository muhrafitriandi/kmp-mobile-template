# 0050. When a login expires

- Status: Proposed
- Date: 2027-01-02
- Builds on: [ADR 0027](0027-offline-writes-outbox.md) (writes made offline), [ADR 0042](0042-remove-user-data.md) (removing a user's data)

## Context and problem statement

A login ends without the user doing anything: it gets too old, or someone ends it on the server. Every request then fails with 401, and the user sees "Something went wrong" on a screen that will never work again. The template has no sign-in, but whoever adds one needs an answer to two questions: where does the user end up, and what happens to the data on the phone?

## Considered options

1. **Remove everything, like a sign-out.** Safe on a shared phone. What the user wrote offline and hasn't sent is lost, although they did nothing wrong.
2. **Keep everything until the next login.** The same person logs in again and goes on. Another person may be next, so the app has to check that.
3. **Leave it to each feature.** Each one shows its own error, and a background task that finds out has nowhere to say so.

## Decision

Option 2, chosen by the owner.

- **The HTTP client notices it in one place** (`LoginExpiry`): it had tokens, the server refused them, and `TokenProvider.refresh()` has no new ones. A user who never logged in has nothing to expire, and a renewal that fails because there is no connection ends nothing.
- **`AppShell` returns to the start route and shows a message.** When a background task found out, both happen once the app is opened.
- **The data stays on the phone.**
- **The app's own login compares the person who logs in with the last one.** For someone else it calls `UserData.removeAll()` before it stores the new tokens. The template can't do this: it doesn't know who the user is.
- **Signing out on purpose still removes everything.** That now includes the tokens the HTTP client holds in memory (`LoginUserData`). Before, the next user's first requests would have carried the last user's login.

## Consequences

- Good: a feature does nothing for it, and nobody loses what they wrote.
- Bad: until the next login, whoever holds the unlocked phone can read what the app shows without a request. An app for which that is too much calls `UserData.removeAll()` in `TokenProvider.refresh()` when the server says the login is over; what wasn't sent is then lost.
- Bad: a form that is open at that moment closes. One whose input matters keeps a draft ([ADR 0044](0044-temporary-stores.md)).
- Your app: the sign-in, a start route that leads to it, and the comparison above.