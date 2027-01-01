# 0048. Notifications from a server: `core:push` over Firebase Cloud Messaging, optional

- Status: Proposed (on hold, owner 2027-01-01: nothing of it is built)
- Date: 2027-01-01
- Builds on: [ADR 0045](0045-core-notification.md) (notifications without a server), [ADR 0047](0047-notification-sounds.md) (sounds), [ADR 0024](0024-environment-values-at-runtime.md) (environment values), [ADR 0043](0043-receiving-files.md) (public files without the user's token), [ADR 0006](0006-android-only-libraries-in-the-android-shell.md) (Android-only libraries)

## Context and problem statement

An app wants to tell its user about something that happened on its server, also when the app isn't running. Only Google's and Apple's own services can reach a phone then. `core:notification` already shows a notification with a topic, a sound, a picture, buttons and a deep link, but only ones the app makes itself.

What is different for a message from a server:

- **Who draws it.** On Android the app's code can, for every message. On iOS the system does, from the message alone, before any of the app's code runs.
- **What can be in it.** About 4 KB of text. So no picture, only its address, and nothing the app already knows.
- **Who may be missing.** Not every app built from this template needs it, has a Firebase project, or a paid Apple account.

Firebase replaced its registration token with the **Firebase installation ID** (FID). The token calls are deprecated since `firebase-messaging` 25.1.0 (Android) and 12.18.0 (iOS). Once an app registers with its FID, messages to its old tokens fail.

## Considered options

**The service**

1. **Firebase (FCM) for both.** One API for the server. On iOS it hands the message to Apple.
2. **FCM for Android, Apple's service (APNs) directly for iOS.** No Firebase in the iOS app, but the server needs two integrations and two kinds of addresses.

**Firebase on iOS**

1. **The official Swift package in the Xcode project,** with a small Swift class behind a Kotlin interface.
2. **Kotlin's import of Swift packages** (`swiftPMDependencies`). Everything stays in Gradle. Its documentation calls it Alpha.
3. **GitLive `firebase-kotlin-sdk`.** One Kotlin API for both. Its messaging part has only the deprecated token, and nothing for receiving a message.
4. **KMPNotifier.** Brings notifications of its own beside ours, and stays on Firebase 12.

**What the server sends to Android**

1. **A notification message.** Firebase draws it itself while the app is in the background: no buttons, no topic versions, not our deep link.
2. **A data message.** The app's code always runs and draws it with `core:notification`.
3. **The new `android_v2` format.** Made for exactly this, but `firebase-messaging` 26.0.3, the newest release, doesn't have its callbacks yet.

**Topics and buttons of a message**

1. **The server sends everything,** as an `AppNotification` in JSON. An old app can then get a handler it doesn't have, texts repeat in every message, and iOS can't show the buttons: it knows only those registered before.
2. **The app declares each kind of message, the server names it.**

**Where the code lives**

1. **In `core:notification`.** Every app with a local reminder would then contain Firebase.
2. **A module of its own, `core:push`.**

## Decision

**FCM for both platforms, in a module of its own, which a new app doesn't have unless it asks for it.**

### Modules

- **`core:push`** registers this phone and turns a message into an `AppNotification`. Firebase is an `implementation` of its `androidMain`; no Firebase type is in its API. It may use `core:common` and `core:notification`, and `core:network` in `androidMain` for pictures.
- **Features don't see it.** They declare their kinds of messages against `core:notification`, which stays free of Firebase. Only the code that sends the address to the app's server uses `core:push`; that is a `data` module, so `FOR_DATA` gets it.
- **On iOS,** a local Swift package, `iosApp/Push`, holds the Firebase package and one class that implements the Kotlin interface `PushConnector`. Kotlin decides, Swift only passes on.

### API

```kotlin
// core:push
interface PushRegistration {
    /** Where the server reaches this phone; null until Firebase answered, and after [unregister]. */
    val address: StateFlow<PushAddress?>

    suspend fun register(): EmptyResult<PushError>

    suspend fun unregister(): EmptyResult<PushError>
}

@JvmInline
value class PushAddress(val value: String) { /* toString() hides it */ }

sealed interface PushError : Error { NotConfigured, Unavailable, NoConnection }

// core:notification
interface NotificationKind {
    val id: String                                    // "orders.shipped"
    suspend fun topic(): NotificationTopic
    suspend fun actions(argument: String): List<NotificationAction> = emptyList()
}

interface Notifications {
    suspend fun areAllowed(): Boolean                 // new; the rest is unchanged
}
```

- **`PushAddress`, not "token".** It holds Firebase's installation ID today. The app and its server treat it as text, so the next change at Firebase is one in this module.
- **`AppNotification` stays as it is** and stands for both sources. What arrives is a small internal class of `core:push`; it is mapped and then forgotten.
- **A kind is found by its `id`,** by list injection, like `NotificationActionHandler`. Its button labels must not depend on `argument`, because iOS learns them when the app starts. A test checks it. Buttons reach the same handlers as today.
- **An unknown kind** (the app is older than the server) is shown in a topic "General" without buttons, and reported.

### The message

Every value is text. Keys: `id`, `kind`, `title`, `text`, `link`, `argument`, `image`.

```json
{ "message": {
  "fid": "<address>",
  "data": { "id": "order-42", "kind": "orders.shipped", "title": "On its way", "text": "Order 42 arrives tomorrow.",
            "link": "kmplate://orders/42", "argument": "42", "image": "https://cdn.example.com/42.jpg" },
  "android": { "priority": "high", "ttl": "86400s" },
  "apns": {
    "headers": { "apns-priority": "10", "apns-collapse-id": "order-42" },
    "payload": { "aps": { "alert": { "title": "On its way", "body": "Order 42 arrives tomorrow." },
      "sound": "reminder_bell.wav", "thread-id": "orders", "category": "orders.shipped", "mutable-content": 1 } } } } }
```

- **No `notification` block:** with it, Firebase draws the message on Android.
- **The texts are ready to show.** The server knows the user's language, because the app sends it together with the address.
- **Never anything private:** it passes Google and Apple, and shows on the lock screen. Send an id and load the rest.

### Android

- `FirebaseMessagingService` maps the message and calls `Notifications.show`, in the foreground too. Topics, sounds, buttons and links work as for a local notification.
- It shows the notification **before it returns**. A background task could come much later, and Android lowers the priority of an app whose urgent messages show nothing. The picture gets 5 seconds (`FileDownloads.savePublicFile`, `https` only), then the texts go alone.
- This is the one place in production code with `runBlocking`: Firebase calls it on its own thread and ends the work when it returns.
- The google-services plugin isn't used. It wants one JSON file per flavor; our environment values do the same job.

### iOS

- **The system shows the message;** the app needs no code for that. Sound and grouping come from `aps`. `NotificationTaps` already opens `link`, because Firebase puts `data` at the same place as our own notifications do.
- **Buttons:** `core:notification` registers every kind as a category when the app starts, and again after a change of language. On a tap it builds the notification from its kind. Local notifications keep registering theirs as now.
- **Pictures** need a Notification Service Extension: a second, small target in Swift without Firebase or Kotlin. It has about 30 seconds; without it, or when it fails, the texts show.
- **Firebase's swizzling is off** (`FirebaseAppDelegateProxyEnabled = NO`): `NotificationTaps` stays the only delegate, and Firebase advises it for SwiftUI apps. A `UIApplicationDelegateAdaptor` passes Apple's token on.

### Registration

- **Nothing registers by itself** (auto-init is off in both apps). The app calls `register()` once the user said yes to notifications. That turns auto-init on, which Firebase remembers, so later starts renew the address without a file of ours.
- **Asking for permission and registering stay separate.** The question is the existing `rememberNotificationPermission`.
- **Signing out:** the app tells its server first, then calls `unregister()`. It also works offline: Android drops what still arrives, and iOS cancels Apple's registration on the phone. `UserData.removeAll()` does the same and deletes the installation ID.
- **The server** keeps several addresses per user and one user per address: the last one who sent it. It deletes an address when Firebase answers `UNREGISTERED` (404).
- **Logs** never hold an address, a text, a link or an argument: only the kind and the outcome.

### Environments

- Keys of `core:push`, per environment: `PROJECT_ID`, `ANDROID_APP_ID`, `ANDROID_API_KEY`, `IOS_APP_ID`, `IOS_API_KEY`. `none` means push is off and `register()` answers `NotConfigured`. Firebase's project number is the second part of the app ID.
- **One Firebase project for each of dev, qa and prod,** as Firebase recommends. An address of one project doesn't work in another, so a test can't reach real users. The build fails when two environments name the same project.
- These values aren't secret. The key that **sends** (a service account) and Apple's `.p8` key are: they stay on the server and in the Firebase console, never in this repository.

### Left out

- **Silent messages that only wake the app.** Apple allows two or three an hour, promises none, and a force-quit app gets none. `core:background` and a refresh when the user comes back do this better.
- **Firebase topics** (broadcast lists). The server knows its users, and "topic" already means something else here.
- **Anything of a server.** The guide gets the message above and the rules for addresses.

## Consequences

- Good: a feature writes its topic, buttons and handlers once, for local and server notifications.
- Good: an app without push has no Firebase, no new permission, no Apple entitlement.
- Good: local notifications don't change.
- Bad: two sides have to match. A new kind needs a release of the app before the server may use it.
- Bad: the server repeats the texts for iOS, and has to name the sound file and category there.
- Bad: about 60 lines of Swift and a second iOS target, which also needs its own signing.
- Bad: the Firebase console's test message is a notification message. In the background, Firebase draws it on Android without buttons. A small script sends the real format.
- Bad: Firebase for iOS 13 needs Xcode 26.2, and our CI uses 16.4. CI has to move first.
- Bad: an Android app with push is about 0.37 MB larger (release build of 2027-01-01) and gets Firebase's and Google Play's own services and receivers in its manifest.
- Android phones without Google Play services get nothing (`Unavailable`).
- **Delivery is never certain.** The app loads the truth from the server when it opens.

| The app is | Android | iOS |
| --- | --- | --- |
| open | our code shows it | the system shows it, as `NotificationTaps` asks |
| in the background, or ended by the system | our code shows it | the system shows it |
| swiped out of the recent apps | our code shows it, except on brands that force stop it then | the system shows it; silent messages don't arrive |
| force stopped in the settings | nothing until the user opens the app | no such state |
| offline | arrives later, within its `ttl` | arrives later; Apple may keep only some |
| not allowed to notify, or topic off | nothing shows | nothing shows; iOS has no topics to turn off |

Look at this again when `firebase-messaging` has the `android_v2` callbacks, or when Kotlin's Swift package import is stable.