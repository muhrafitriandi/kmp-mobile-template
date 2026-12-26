# 0037. One setup for every image

- Status: Proposed
- Date: 2026-12-25
- Decided by: KMP-6101 and KMP-6102 in `docs/ROADMAP.md`

## Context and problem statement

Coil was in the project without any setup, so images ran on its defaults: a network client of their own, without the app's timeouts, retries, log or certificate pins, and on iOS a disk cache in the temporary directory, which the system empties between launches. Each screen placed `AsyncImage` itself, and an image that failed stayed a gray box.

## Considered options

1. **The API's `HttpClient` for images.** One client, but an image's host would get the user's token and the app's client id.
2. **A client of its own type on the same engine**, and one Coil `ImageLoader` for the app.
3. **A `core:image` module** around both. The network part belongs to `core:network` and the drawing to `core:presentation`; the module would hold one class.

## Decision

Option 2.

1. **`MediaHttpClient`** (`core:network`) is the client for public files on any host. It shares the engine (so pins and the debug inspector), the timeouts, the retries and the log with the API's client. It sends no token and none of the app's headers, follows redirects, and never logs a file's content. As a type of its own it can't be injected in place of the API's client by mistake.
2. **`AppImages`** (`:composeApp`, the one module that sees both the network and the UI) builds the `ImageLoader`: a fifth of the app's memory, 100 MB on disk. `AppShell` gives it to Coil. Coil's own search for a network client is off, so a forgotten setup fails instead of loading by other rules.
3. **`AppDirectories.cache`** is each platform's caches directory: never backed up, emptied by the system only when space runs out.
4. **`RemoteImage`** (`core:presentation`) is the only way a feature shows a picture from a URL (KMP-6102). It remembers which pictures failed for as long as the app runs, so a broken one keeps its fallback icon while it is tried again, in a list and on the next screen. The icon takes 40% of the picture's size.

A file is kept until space is needed, whatever the server's cache headers say (Coil's default). A picture that changes needs a new URL. An answer that isn't a picture (404, 500) is never kept: Coil would, and a picture that was missing for a moment would stay missing.

## Consequences

- Good: an image seen once shows offline, on both platforms, and hosts of images learn nothing about the user.
- Good: a feature module has no image or network library in its build file.
- Bad: a picture that needs the user's token can't be loaded this way. It needs a client of its own, limited to that host.