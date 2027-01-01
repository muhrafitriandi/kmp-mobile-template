# 0047. Notification sounds belong to the topic, in one file for both apps

- Status: Proposed
- Date: 2027-01-01
- Builds on: [ADR 0045](0045-core-notification.md)

## Context and problem statement

A notification can have a sound of the app's own. Android sets the sound on a channel, which the user controls and the app can't change afterwards. iOS sets it on each notification, and plays its own sound instead of a file it can't use, without saying so.

## Considered options

What has the sound:

1. **The notification.** Natural on iOS. Android would need a channel for each sound, all in the user's settings.
2. **The topic,** which is a channel on Android already.

How a new sound reaches people who have the app:

1. **The sound in the channel's id.** Every change makes a new channel, also one that nobody needs.
2. **A version of the topic,** raised on purpose.

Where the file is:

1. **One per platform.** Two copies to keep the same.
2. **In `composeResources`.** Android's channels can't play from there, and iOS would need a copy in the user's files at run time.
3. **Android's `res/raw`, which the Xcode project takes as a folder.** One file, no copy step.

## Decision

- **The topic has the sound:** `Default`, `Silent` or `Custom(BundledSound)`. `BundledSound` is an enum in `core:notification`, because both apps keep their sounds in one place for the whole app.
- **`NotificationTopic.version`** is raised together with the sound. Version 1 is the channel with the topic's own id, so channels from before stay. A newer version makes a channel, takes over vibration and badge, and deletes the older one.
- **What the user changed wins.** A channel with another importance, with a sound of the user's or turned off stays as it is, whatever the version.
- **One WAV in `res/raw` for both apps.** `NotificationSoundsTest` checks that every sound has a file that both systems play; Android's `when` over the enum doesn't compile without the file; the iOS build in CI looks for it in the app.
- **The phone decides what is heard.** The app never plays a sound itself.

## Consequences

- Good: a new sound is a file, an enum entry and a line for Android, with no library and no generated code.
- Good: a notification that waits for its time keeps its sound when the app is closed.
- Bad: a new sound without a new version reaches only new installs.
- Bad: Android's settings show how many channels an app deleted, and a deleted channel takes its shown notifications with it. Raise a version rarely.
- Bad: Android 8 to 10 don't say whether the user chose the sound, so a new version replaces it there.
- Android advises against addresses of an app's resources, because their numbers can change. The address here has the name, which stays: never rename a sound after release.
- On iOS a file that is missing is reported, and the phone's own sound plays.
