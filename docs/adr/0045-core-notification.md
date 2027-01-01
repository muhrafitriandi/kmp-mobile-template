# 0045. `core:notification`: notifications without a server

- Status: Proposed
- Date: 2026-12-27
- Builds on: [ADR 0022](0022-core-platform.md) (which left permissions to the first feature that needs one), [ADR 0017](0017-background-work.md) (background work)

## Context and problem statement

An app wants to remind its user of something, now or later, and open the right screen on a tap. This is the first feature of the template that has to ask for a permission.

## Considered options

Where it lives:

1. **A package in `core:platform`.** One module less, but every app would then ask for Android's notification permission in its manifest, also one that never shows any.
2. **A module of its own.** An app that doesn't need it deletes one module.

How Android waits for the time (iOS keeps a scheduled notification itself):

1. **`AlarmManager`.** On time within minutes, also while the phone rests. Android forgets every alarm when the phone restarts, so it needs a receiver for the restart and a file with everything that is scheduled. To the minute it needs one more permission, which Google Play allows only alarm clocks and calendars.
2. **WorkManager through `core:background`.** Survives a restart and an update of the app, without a receiver, a file or a library that isn't here already. It can be late, by hours while the phone lies unused.

## Decision

- **A module of its own, `core:notification`,** for `presentation`. A `data` module that has to notify may get it later, once one needs to.
- **It may use `core:background`** in its `androidMain`, and no other core but `core:common` (`CoreModules.FOR_NOTIFICATION`). The reminder is an ordinary background task (option 2). An alarm clock is not what it is for, and `Notifications.schedule` says so.
- **The permission is a question, not a state.** `rememberNotificationPermission` asks and reports one answer: allowed or not. Whether the system really showed its question doesn't matter to a feature: after a no it does the same, say what won't work and offer the settings. It asks right after the user chose something that needs a notification, never at the first start.
- **No controller for permissions in general.** Each one is asked for in its own way, and the camera or the location has no user here.
- **A picture is a file on the device** (`AppNotification.image`, a `LocalFile`), never a URL: the phone may be offline when the notification shows, and iOS takes only files. The module copies it when the notification is scheduled, because a downloaded or picked file is deleted after a day, and iOS moves the file it gets. On Android it also turns and shrinks the picture, with the platform's own classes. A picture that can't be read never stops the texts.
- **A button either opens a screen or does something without the app** (`NotificationAction.Open` and `Run`), because Android 12 and later stop a button that does work from opening a screen afterwards. `Run` names a `NotificationActionHandler` of the feature, found by list injection: a function can't be kept with a notification that outlives the app. At most three, as Android shows.
- **On Android the work of a button is a background task,** which repeats when it was interrupted. iOS runs it at once, in the half minute it gives the app: a background task there waits for a time iOS chooses, which may be hours later.
- **iOS learns a set of buttons when a notification with them is scheduled,** not at the start of the app as Apple suggests. So a feature declares them once, in the notification, and they follow the app's language. If a phone shows none, declare them at the start instead.
- **A tap opens a deep link,** so a notification needs no way in of its own.

## Consequences

- Good: no server, no new library. An app without the module has no permission.
- Good: one way to open a screen from outside, already tested.
- Bad: on Android a reminder can be late. An app that must be on time needs option 1.
- Bad: after a force stop, Android shows a reminder only when the user opens the app again. Option 1 wouldn't help: a force stop cancels alarms too. Some brands also do it when the user swipes the app out of the recent apps, unless the user allows it to start itself. The template has no screen for that setting, because every brand has its own.
- Bad: another exception to "a core depends on `core:common` only".
- The texts wait in WorkManager's own database, which isn't encrypted, and show on the lock screen: never a secret. They go with the user's data; as with every finished task, bytes may stay in that file until it is written over (ADR 0042).
- A waiting picture isn't encrypted and shows on the lock screen: never a private one. Android's copy is deleted when the notification shows, is cancelled or is replaced, and with the user's data; iOS keeps its own.
- Bad: a repeated reminder loses its picture, because neither system hands it back.
- Bad: the receiver of a button asks Koin for what it needs, because Android creates it. It is the only class outside `:composeApp` that does.
- Messages from a server (Firebase, APNs) need an account and a library: another ADR. Their pictures need an app extension on iOS.