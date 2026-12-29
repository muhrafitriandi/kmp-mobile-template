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

1. **`MediaHttpClient`** (`core:network`) is the client for public files on any host. It shares the engine (so pins and the debug inspector) and the log with the API's client. It gives up sooner on a host that doesn't answer (ten seconds, twice), because such a host holds up the other pictures. It sends no token and none of the app's headers, follows redirects, and never logs a file's content. As a type of its own it can't be injected in place of the API's client by mistake.
2. **`AppImages`** (`:composeApp`, the one module that sees both the network and the UI) builds the `ImageLoader`: a fifth of the app's memory, 100 MB on disk. `AppShell` gives it to Coil. Coil's own search for a network client is off, so a forgotten setup fails instead of loading by other rules.
3. **`AppDirectories.cache`** is each platform's caches directory: never backed up, emptied by the system only when space runs out.
4. **`RemoteImage`** (`core:presentation`) is the only way a feature shows a picture from a URL (KMP-6102). It remembers which pictures failed for as long as the app runs, so a broken one keeps its fallback icon while it is tried again, in a list and on the next screen. The icon takes 40% of the picture's size. While a picture loads, its space shimmers like the app's skeletons, from 0.2 seconds on. A picture that took long to fail is tried again after a minute.
5. **Pictures are there sooner.** A larger picture starts as the smaller one that is still in memory (a list's thumbnail on the page behind it). `PreloadImages` loads the pictures of a list's next five rows, and goes on with those of the last five that left the screen, so scrolling past doesn't start a download over. Two requests for one picture share a download.
6. **A request says that it wants an image** (`Accept: image/*,*/*;q=0.8`, as browsers do; KMP-6103). Debug builds leave those out of Chucker's history, where they buried the API calls. A second engine without the inspector was the other way: a second connection pool and a binding of its own on each platform, and it would have hidden file downloads too.

A file is kept until space is needed, whatever the server's cache headers say (Coil's default). A picture that changes needs a new URL. An answer that isn't a picture (404, 500) is never kept: Coil would, and a picture that was missing for a moment would stay missing.

## Consequences

- Good: an image seen once shows offline, on both platforms, and hosts of images learn nothing about the user.
- Good: a feature module has no image or network library in its build file.
- Bad: a list loads the full file for a thumbnail. Only a server can give a smaller one; when the backend does, `AppImages` is the place that asks for the right size.
- Bad: a picture that needs the user's token can't be loaded this way. It needs a client of its own, limited to that host.